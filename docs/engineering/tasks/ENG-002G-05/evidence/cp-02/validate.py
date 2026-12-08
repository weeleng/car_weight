"""Offline policy model. All credential and service identities are synthetic state."""
import copy
import json
import unittest
from pathlib import Path

from jsonschema import Draft202012Validator, FormatChecker
from openapi_spec_validator import validate
from openapi_spec_validator.readers import read_from_filename

HERE = Path(__file__).resolve().parent
CONTRACT = HERE.parents[1] / 'contracts/cp-02'
FIXTURES = json.loads((HERE / 'fixtures.json').read_text())


class Denied(Exception):
    pass


def authorize(subject, credential, binding, events, *, now=130,
              action='EVENT_SUBMIT', claim=('PAD-DEMO', 'PAD'),
              available=True, fresh=True, secure=True):
    def require(condition, code):
        if not condition:
            raise Denied(code)

    require(secure, 'UNAUTHENTICATED')
    require(available and fresh, 'AUTH_SERVICE_UNAVAILABLE')
    require(credential is not None, 'UNAUTHENTICATED')
    require(credential['valid'] and credential['kind'] == 'terminal',
            'INVALID_CREDENTIAL')
    require(subject['enabled'], 'TERMINAL_DISABLED')
    require(not credential['revoked'], 'CREDENTIAL_REVOKED')
    require(now < min(credential['expires'], credential['rotationEnd']),
            'CREDENTIAL_EXPIRED')
    require(action in subject['scope'], 'INSUFFICIENT_SCOPE')
    require(claim[0] == subject['id'], 'TERMINAL_ID_MISMATCH')
    require(claim[1] == subject['type'], 'TERMINAL_TYPE_MISMATCH')

    contexts = []
    for event in events:
        require(binding is not None and binding['start'] <= now < binding['end']
                and event['device'] == binding['device'], 'DEVICE_NOT_AUTHORIZED')
        require(subject['tenant'] == binding['tenant'] == event['tenant'],
                'TENANT_SCOPE_VIOLATION')
        require(event['vehicle'] == binding['vehicle'], 'VEHICLE_BINDING_MISMATCH')
        require(event['project'] == binding['project'], 'PROJECT_NOT_AUTHORIZED')
        if event['historical']:
            require(binding['history'] and event['sourceTime'] is not None
                    and event.get('historicalTenant') == subject['tenant'],
                    'HISTORICAL_SCOPE_UNRESOLVED')
        contexts.append((subject['id'], subject['tenant'], event['id'],
                         action, binding['version']))
    return contexts


def accept_context(context, *, trusted_service, expected, current_version):
    if not trusted_service or context != expected or context[-1] != current_version:
        raise Denied('INSUFFICIENT_SCOPE')
    return context


def public_error(reason, *, query=False):
    if reason == 'AUTH_SERVICE_UNAVAILABLE':
        return 503, {'code': reason}
    if reason in {'UNAUTHENTICATED', 'INVALID_CREDENTIAL', 'TERMINAL_DISABLED',
                  'CREDENTIAL_REVOKED', 'CREDENTIAL_EXPIRED'}:
        return 401, {'code': 'UNAUTHENTICATED'}
    return (404, {'code': 'NOT_FOUND'}) if query else (403, {'code': 'FORBIDDEN'})


def audit(source):
    allowed = ('auditId', 'requestId', 'terminalId', 'credentialId', 'tenantId',
               'projectId', 'sourceDeviceRef', 'action', 'authorizationResult',
               'internalReasonCode', 'bindingVersion', 'serverTime', 'traceId')
    return {key: source[key] for key in allowed if key in source}


class CandidateTest(unittest.TestCase):
    def setUp(self):
        self.f = copy.deepcopy(FIXTURES)

    def run_policy(self, events=None, **kwargs):
        f = self.f
        return authorize(f['subject'], f['credential'], f['binding'],
                         [f['event']] if events is None else events, **kwargs)

    def deny(self, code, **kwargs):
        with self.assertRaises(Denied) as caught:
            self.run_policy(**kwargs)
        self.assertEqual(str(caught.exception), code)

    def test_openapi_and_example_schemas(self):
        spec, uri = read_from_filename(str(CONTRACT / 'openapi.yaml'))
        validate(spec, base_uri=uri)
        schema = json.loads((CONTRACT / 'auth.schema.json').read_text())
        Draft202012Validator.check_schema(schema)
        examples = {'token-request': 'TokenRequest', 'token-response': 'TokenResponse',
                    'binding': 'Binding', 'expired': 'Error', 'revoked': 'Error'}
        for name, ref in examples.items():
            with self.subTest(name=name):
                data = json.loads((CONTRACT / 'examples' / (name + '.json')).read_text())
                Draft202012Validator(schema['$defs'][ref], format_checker=FormatChecker()).validate(data)
        ctx = {name: 'DEMO' for name in schema['$defs']['Context']['required']}
        ctx.update(audience='INGEST', action='EVENT_SUBMIT', originalSha256='0' * 64,
                   serverTime='2026-12-08T00:00:00Z', expiresAt='2026-12-08T00:01:00Z')
        validator = Draft202012Validator(schema['$defs']['Context'], format_checker=FormatChecker())
        validator.validate(ctx)
        self.assertFalse(validator.is_valid(dict(ctx, externalHeader='DEMO')))

    def test_pad_host_and_temporary_takeover(self):
        first = self.run_policy()
        self.f['subject'].update(id='HOST-DEMO', type='VEHICLE_HOST')
        host = self.run_policy(claim=('HOST-DEMO', 'VEHICLE_HOST'))
        self.assertEqual(first[0][2], host[0][2])
        self.f['subject'].update(id='TEMP-DEMO', type='PAD')
        self.f['binding'].update(start=125, end=140)
        self.run_policy(claim=('TEMP-DEMO', 'PAD'))
        self.deny('DEVICE_NOT_AUTHORIZED', claim=('TEMP-DEMO', 'PAD'), now=140)

    def test_authorized_history_and_replacement(self):
        self.f['event'].update(historical=True, historicalTenant='TENANT-A', terminalTime=-10)
        self.run_policy()
        self.f['subject']['id'] = 'NEW-PAD'
        self.assertEqual(self.run_policy(claim=('NEW-PAD', 'PAD'))[0][0], 'NEW-PAD')

    def test_query_and_batch(self):
        self.run_policy(action='EVENT_STATUS_QUERY')
        extra = dict(self.f['event'], id='ISSUER/SOURCE-DEMO/1/11')
        self.assertEqual(len(self.run_policy(events=[self.f['event'], extra],
                                             action='EVENT_BATCH_SUBMIT')), 2)
        extra['device'] = 'OTHER'
        self.deny('DEVICE_NOT_AUTHORIZED', events=[self.f['event'], extra],
                  action='EVENT_BATCH_SUBMIT')

    def test_credentials_and_identity_rejections(self):
        for key, value, code in [
            ('valid', False, 'INVALID_CREDENTIAL'), ('kind', 'user', 'INVALID_CREDENTIAL'),
            ('expires', 130, 'CREDENTIAL_EXPIRED'), ('revoked', True, 'CREDENTIAL_REVOKED')]:
            with self.subTest(key=key):
                self.f = copy.deepcopy(FIXTURES)
                self.f['credential'][key] = value
                self.deny(code)
        self.f = copy.deepcopy(FIXTURES)
        self.deny('TERMINAL_ID_MISMATCH', claim=('OTHER', 'PAD'))
        self.deny('TERMINAL_TYPE_MISMATCH', claim=('PAD-DEMO', 'VEHICLE_HOST'))
        self.f['subject']['enabled'] = False
        self.deny('TERMINAL_DISABLED')
        self.f['credential'] = None
        self.deny('UNAUTHENTICATED')

    def test_scope_and_history_rejections(self):
        for key, code in [('device', 'DEVICE_NOT_AUTHORIZED'), ('vehicle', 'VEHICLE_BINDING_MISMATCH'),
                          ('project', 'PROJECT_NOT_AUTHORIZED'), ('tenant', 'TENANT_SCOPE_VIOLATION')]:
            with self.subTest(key=key):
                self.f = copy.deepcopy(FIXTURES)
                self.f['event'][key] = 'OTHER'
                self.deny(code)
                if key == 'tenant':
                    self.deny(code, action='EVENT_STATUS_QUERY')
        self.f = copy.deepcopy(FIXTURES)
        self.f['event'].update(historical=True, historicalTenant='TENANT-A', sourceTime=None)
        self.deny('HISTORICAL_SCOPE_UNRESOLVED')
        self.f['event']['sourceTime'] = 20
        self.f['binding']['history'] = False
        self.deny('HISTORICAL_SCOPE_UNRESOLVED')
        self.f['binding'] = None
        self.deny('DEVICE_NOT_AUTHORIZED')

    def test_binding_rotation_and_revocation_boundaries(self):
        self.deny('DEVICE_NOT_AUTHORIZED', now=99)
        self.run_policy(now=100)
        self.f['credential'].update(expires=230, rotationEnd=210)
        self.run_policy(now=199)
        self.deny('DEVICE_NOT_AUTHORIZED', now=200)
        self.f['credential']['rotationEnd'] = 160
        self.run_policy(now=159)
        self.deny('CREDENTIAL_EXPIRED', now=160)
        self.f['credential']['rotationEnd'] = 230
        self.run_policy(now=160)  # replacement credential
        self.f['credential']['revoked'] = True
        self.deny('CREDENTIAL_REVOKED', now=160)

    def test_outage_staleness_and_context_reevaluation(self):
        context = self.run_policy()[0]
        self.assertEqual(accept_context(context, trusted_service=True,
                                         expected=context, current_version=7), context)
        for trusted, expected, version in [(False, context, 7), (True, context, 8),
                                            (True, ('OTHER', *context[1:]), 7)]:
            with self.subTest(trusted=trusted, version=version):
                with self.assertRaises(Denied):
                    accept_context(context, trusted_service=trusted, expected=expected,
                                   current_version=version)
        self.deny('AUTH_SERVICE_UNAVAILABLE', fresh=False)
        self.deny('AUTH_SERVICE_UNAVAILABLE', available=False)

    def test_transfer_does_not_change_original_identity(self):
        context = self.run_policy()[0]
        self.f['binding']['tenant'] = self.f['subject']['tenant'] = 'TENANT-B'
        self.deny('TENANT_SCOPE_VIOLATION')
        self.f['event'].update(tenant='TENANT-B', historical=True,
                               historicalTenant='TENANT-A')
        self.deny('HISTORICAL_SCOPE_UNRESOLVED')
        self.assertEqual(self.f['event']['id'], context[2])

    def test_minimal_error_and_audit(self):
        self.assertEqual(public_error('TENANT_SCOPE_VIOLATION', query=True),
                         (404, {'code': 'NOT_FOUND'}))
        self.assertEqual(public_error('DEVICE_NOT_AUTHORIZED', query=True),
                         (404, {'code': 'NOT_FOUND'}))
        self.assertEqual(public_error('CREDENTIAL_EXPIRED'),
                         public_error('CREDENTIAL_REVOKED'))
        cleaned = audit({'requestId':'DEMO', 'accessToken':'CANARY',
                         'credentialProof':'CANARY', 'original':'CANARY',
                         'operatorRef':'CANARY'})
        self.assertEqual(cleaned, {'requestId':'DEMO'})


if __name__ == '__main__':
    unittest.main(verbosity=2)
