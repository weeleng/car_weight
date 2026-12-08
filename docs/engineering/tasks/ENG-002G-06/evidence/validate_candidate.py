"""Offline candidate structure and cross-record semantics. No services."""
import base64
import copy
import hashlib
import json
from pathlib import Path
import yaml
from jsonschema import Draft202012Validator, FormatChecker
from openapi_spec_validator import validate

ROOT = Path(__file__).resolve().parents[1] / 'contracts'
api_file = ROOT / 'openapi-candidate.yaml'
api = yaml.safe_load(api_file.read_text())
schema = json.loads((ROOT / 'schemas/ingest.schema.json').read_text())
Draft202012Validator.check_schema(schema)
validate(api, base_uri=api_file.as_uri())
print('OpenAPI 3.1, external references and Draft 2020-12 meta-schema valid')


def candidate(kind):
    return Draft202012Validator({**schema,'$ref':f'#/$defs/{kind}'},format_checker=FormatChecker())


def example(name):
    return json.loads((ROOT / 'examples' / (name+'.json')).read_text())


def u64(value):
    return isinstance(value,str) and value.isascii() and value.isdecimal() and str(int(value))==value and int(value)<2**64


examples={'pad-single':'SingleRequest','vehicle-single':'SingleRequest',
          'multi-bucket-batch':'BatchRequest','accepted-response':'SingleResponse',
          'committed-response':'SingleResponse','conflict-response':'SingleResponse',
          'duplicate-response':'SingleResponse','invalid-response':'Error',
          'batch-response':'BatchResponse'}
for name,kind in examples.items():
    data=example(name)
    candidate(kind).validate(data)
    for event in data.get('events',[]):
        assert all(u64(event['source']['identity'][key]) for key in ('epoch','eventSeq'))
        original=event['original']
        raw=base64.b64decode(original['bytes'],validate=True)
        assert 1<=len(raw)<=8192 and base64.b64encode(raw).decode()==original['bytes']
        assert hashlib.sha256(raw).hexdigest()==original['sha256']
    print('valid',name,kind)
assert all(u64(x) for x in ('0','9007199254740993','18446744073709551615'))
assert not any(u64(x) for x in ('-1','00','18446744073709551616',1,'１'))
print('U64 syntax/representation boundaries checked; no issuance claim')


def matches(body, result):
    events = body['events']
    items = result['results']
    return (result['requestId']==body['requestId'] and len(items)==len(events)
            and {item['index'] for item in items}==set(range(len(events)))
            and all(item['identity']==events[item['index']]['source']['identity'] for item in items))


batch=example('multi-bucket-batch')
result=example('batch-response')
assert matches(batch,result)
bad=copy.deepcopy(result)
bad['results'][0]['index']=bad['results'][1]['index']
assert not matches(batch,bad)
bad=example('committed-response')
bad['results'][0]['code']='UNKNOWN'
assert not candidate('SingleResponse').is_valid(bad)
bad=example('committed-response')
del bad['results'][0]['platform']['recordId']
assert not candidate('SingleResponse').is_valid(bad)
bad=example('pad-single')
bad['unknownField']=42
assert not candidate('SingleRequest').is_valid(bad)
status={'200','202','400','401','403','404','409','413','415','422','429','503'}
assert status == {code for p in api['paths'].values() for m in p.values() for code in m['responses']}
print('checked batch correspondence, 4 negative cases and 12 HTTP response codes')
