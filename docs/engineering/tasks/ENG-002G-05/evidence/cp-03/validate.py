"""Offline candidate model. No database, authentication service or T1."""
import base64
import binascii
from collections import Counter
from concurrent.futures import ThreadPoolExecutor
from hashlib import sha256
import json
from pathlib import Path
import re
from threading import Barrier, Lock
import unittest

from jsonschema import Draft202012Validator, FormatChecker
from referencing import Registry, Resource

CONTRACT = Path(__file__).resolve().parents[2] / 'contracts/cp-03'
KEYS = ('issuer', 'deviceUid', 'epoch', 'eventSeq')
U64 = 2**64 - 1


def identity(fields):
    values = tuple(fields.get(key) for key in KEYS)
    for value in values[:2]:
        if not isinstance(value, str) or not re.fullmatch(r'[A-Za-z0-9._:-]{1,64}', value):
            raise ValueError('name')
    for value in values[2:]:
        if (not isinstance(value, str) or not re.fullmatch(r'0|[1-9][0-9]{0,19}', value)
                or int(value) > U64):
            raise ValueError('u64')
    return values


def original(encoded, supplied):
    try:
        raw = base64.b64decode(encoded, validate=True)
    except (ValueError, binascii.Error):
        raise ValueError('encoding') from None
    if not raw or len(raw) > 8192 or base64.b64encode(raw).decode() != encoded:
        raise ValueError('encoding')
    if sha256(raw).hexdigest() != supplied:
        raise ValueError('digest')
    return raw


def authorize(event_time, history, *, now=100, tenant='A', historical_projects=('P',),
              historical_permission=True, trusted=True, current=True,
              terminal_time=None, claimed_historical=False):
    # history is server-side evidence, not part of the request body.
    if not current or not trusted or event_time is None:
        return False
    matches = [(t, p) for start, end, t, p in history if start <= event_time < end]
    if len(matches) != 1:
        return False
    owner, project = matches[0]
    if terminal_time is not None and terminal_time < event_time:
        return False
    return (owner == tenant and project in historical_projects and
            (event_time >= now or historical_permission))


class Model:
    def __init__(self):
        self.records = {}
        self.conflicts = []
        self.lock = Lock()
        self.available = True

    def submit(self, key, raw, *, tenant='A', allowed=True, request='r',
               terminal='PAD', projection=1, annex=None, version='1.0'):
        if not allowed:
            return 'HIDDEN'
        if not self.available:
            return 'UNAVAILABLE'
        with self.lock:
            if key not in self.records:
                self.records[key] = (tenant, raw, projection, 'ACCEPTED')
                return 'NEW'
            owner, stored, stored_projection, state = self.records[key]
            if owner != tenant:
                return 'HIDDEN'
            if stored != raw or stored_projection != projection:
                self.conflicts.append({'requestId': request, 'terminalId': terminal,
                                       'reason': 'ORIGINAL' if stored != raw else 'PROJECTION'})
                return 'CONFLICT'
            return 'DUPLICATE_COMMITTED' if state == 'COMMITTED' else state

    def transition(self, key, state):
        with self.lock:
            self.records[key] = (*self.records[key][:3], state)

    def query(self, key, *, tenant='A', allowed=True):
        with self.lock:
            row = self.records.get(key)
            return row[-1] if allowed and row and row[0] == tenant else 'HIDDEN'

    def batch(self, items):
        # Preflight candidate. No mutation until the entire batch passes.
        if any(not allowed or not raw for _, raw, allowed in items):
            return 'REJECTED'
        if len({key for key, _, _ in items}) != len(items):
            return 'REJECTED'
        return [(index, key, self.submit(key, raw)) for index, (key, raw, _) in enumerate(items)]


K = ('SYNTH', 'DEMO', '0', '1')
L = ('SYNTH', 'DEMO', '0', '2')


class Validation(unittest.TestCase):
    def test_m1_structural_and_u64(self):
        names = ('identity','idempotency','conflict')
        schemas = {n: json.loads((CONTRACT / f'{n}.schema.json').read_text()) for n in names}
        registry = Registry().with_resources(
            (f'https://example.invalid/{n}.schema.json', Resource.from_contents(schema))
            for n, schema in schemas.items())
        vectors = json.loads((CONTRACT / 'vectors.json').read_text())
        cp01 = json.loads((CONTRACT.parent / 'cp-01/schemas/ingest.schema.json').read_text())
        self.assertEqual({k:v for k,v in schemas['identity'].items() if k != '$schema'},
                         cp01['$defs']['Identity'])
        for name, vector in zip(names, ('identity','batchResult','conflict')):
            schema = dict(schemas[name], **{'$id': f'https://example.invalid/{name}.schema.json'})
            Draft202012Validator.check_schema(schema)
            Draft202012Validator(schema, registry=registry, format_checker=FormatChecker()).validate(vectors[vector])
        Draft202012Validator(schemas['identity']).validate(vectors['overflow'])
        with self.assertRaises(ValueError):
            identity(vectors['overflow'])
        data = vectors['identity']
        for n in ('0',str(2**53-1),str(2**53),str(2**53+1),str(U64)):
            self.assertEqual(identity(dict(data, eventSeq=n))[-1],n)
        for v in ('-1','01','＋1','١',None,2**53,'1 ','%31'):
            with self.subTest(v=v), self.assertRaises(ValueError):
                identity(dict(data, epoch=v))
        for v in ('A/B','Ä','A%41',' A','',None):
            with self.subTest(v=v), self.assertRaises(ValueError):
                identity(dict(data, issuer=v))
        for key in KEYS:
            with self.assertRaises(ValueError):
                identity({k:v for k,v in data.items() if k != key})
        self.assertNotEqual(identity(data),identity(dict(data, issuer=data['issuer'].lower())))

    def test_m2_cross_request_terminal_and_batch(self):
        m = Model()
        self.assertEqual(m.submit(K,b'a',request='a'), 'NEW')
        self.assertEqual(m.submit(K,b'a',request='b',terminal='HOST'), 'ACCEPTED')
        self.assertEqual(m.submit(L,b'a',request='a'), 'NEW')
        m.transition(K,'COMMITTED')
        self.assertEqual(m.submit(K,b'a',terminal='PAD-REPLACEMENT'), 'DUPLICATE_COMMITTED')
        self.assertEqual(m.batch([(K,b'a',True),(L,b'a',True)]),
                         [(0,K,'DUPLICATE_COMMITTED'),(1,L,'ACCEPTED')])

    def test_m3_original_and_projection(self):
        raw = b'{"a": 1}'
        digest = sha256(raw).hexdigest()
        self.assertEqual(original(base64.b64encode(raw).decode(),digest),raw)
        for encoded, supplied in [('YR==',sha256(b'a').hexdigest()),('YQ==\n',sha256(b'a').hexdigest()),('YQ==','0'*64)]:
            with self.assertRaises(ValueError):
                original(encoded,supplied)
        m = Model()
        self.assertEqual(m.submit(K,raw),'NEW')
        self.assertEqual(m.submit(K,b'{"a":1}'),'CONFLICT')
        self.assertEqual(m.submit(L,raw),'NEW')
        self.assertEqual(m.submit(K,raw,projection=2),'CONFLICT')
        self.assertEqual(m.submit(K,raw,annex='different terminal metadata',version='1.1'),'ACCEPTED')
        # A simulated digest collision does not control the byte comparison.
        self.assertEqual(m.submit(K,b'a different original'),'CONFLICT')
        self.assertEqual(m.records[K][1],raw)

    def test_m4_temporal_binding_counterexamples(self):
        history = [(0,50,'A','P'),(50,80,'A','Q'),(80,120,'B','R')]
        for terminal in ('PAD offline','HOST offline','new terminal','rotated credential'):
            with self.subTest(terminal=terminal):
                self.assertTrue(authorize(20,history))
        self.assertTrue(authorize(65,history,historical_projects=('Q',)))
        self.assertFalse(authorize(-1,history))
        self.assertFalse(authorize(49,history,historical_projects=('Q',)))
        self.assertFalse(authorize(20,history,historical_permission=False,claimed_historical=False))
        self.assertFalse(authorize(20,history,terminal_time=19))
        self.assertFalse(authorize(None,history))
        self.assertFalse(authorize(20,history,trusted=False))
        self.assertFalse(authorize(20,[]))
        self.assertFalse(authorize(20,history,tenant='B',historical_projects=('P','R')))
        self.assertTrue(authorize(80,history,tenant='B',historical_projects=('R',)))
        self.assertFalse(authorize(20,history+[(0,30,'A','P')]))
        self.assertFalse(authorize(20,history,current=False))

    def test_m5_concurrency(self):
        for scenario, n in [('same2',2),('same10',10),('same50',50),
                            ('conflict',10),('distinct',10),('batch',10),('query',10)]:
            outcomes = Counter()
            for _ in range(20):
                m = Model()
                barrier = Barrier(n)
                def work(i):
                    barrier.wait(timeout=15)
                    if scenario == 'batch' and i % 2:
                        return m.batch([(K,b'a',True)])[0][2]
                    if scenario == 'query' and i % 2:
                        return 'QUERY_' + m.query(K)
                    key = (*K[:3],str(i)) if scenario == 'distinct' else K
                    raw = b'b' if scenario == 'conflict' and i % 2 else b'a'
                    return m.submit(key,raw)
                with ThreadPoolExecutor(max_workers=n) as pool:
                    observed = Counter(pool.map(work, range(n)))
                outcomes.update(observed)
                self.assertEqual(observed['NEW'],n if scenario=='distinct' else 1)
                self.assertEqual(observed['CONFLICT'],n//2 if scenario=='conflict' else 0)
                self.assertEqual(len(m.records),n if scenario=='distinct' else 1)
                if scenario == 'query':
                    self.assertEqual(observed['QUERY_HIDDEN']+observed['QUERY_ACCEPTED'], n//2)
                    self.assertEqual(observed['ACCEPTED'],n//2-1)
                elif scenario != 'distinct':
                    self.assertEqual(observed['ACCEPTED'],n-1-observed['CONFLICT'])
                if scenario == 'conflict':
                    self.assertIn(m.records[K][1], (b'a',b'b'))
                    self.assertEqual(len(m.conflicts),n//2)
            print(f'CONCURRENCY {scenario} rounds=20 units={n} exceptions=0 outcomes={dict(sorted(outcomes.items()))}',flush=True)

    def test_m6_preflight_conflict_and_disclosure(self):
        m = Model()
        for batch in ([(K,b'a',True),(L,b'a',False)],[(K,b'a',True),(L,b'',True)],
                      [(K,b'a',True),(K,b'a',True)],[(K,b'a',True),(K,b'b',True)]):
            self.assertEqual(m.batch(batch),'REJECTED')
            self.assertFalse(m.records)
        self.assertEqual(m.submit(K,b'a'),'NEW')
        self.assertEqual(m.submit(K,b'b',tenant='B'),'HIDDEN')
        self.assertEqual(m.query(K,tenant='B'),m.query(L,tenant='B'))
        self.assertEqual(m.query(K,allowed=False),'HIDDEN')
        self.assertEqual(m.submit(K,b'b',annex={'credential':'CANARY'},request='safe'),'CONFLICT')
        self.assertEqual(len(m.records),1)
        self.assertEqual(m.records[K][1],b'a')
        self.assertEqual(set(m.conflicts[0]),{'requestId','terminalId','reason'})
        self.assertNotIn('CANARY',repr(m.conflicts))

    def test_m7_state_and_recovery(self):
        m = Model()
        self.assertEqual(m.submit(K,b'a'),'NEW')
        self.assertEqual(m.query(K),'ACCEPTED')
        for state in ('PROCESSING','UNKNOWN'):
            m.transition(K,state)
            self.assertEqual(m.submit(K,b'a'),state)
            self.assertEqual(m.query(K),state)
        m.available = False
        self.assertEqual(m.submit(K,b'a'),'UNAVAILABLE')
        m.available = True
        m.transition(K,'COMMITTED')
        self.assertEqual(m.submit(K,b'a',allowed=False),'HIDDEN')
        self.assertEqual(m.submit(K,b'a',request='after response loss'),'DUPLICATE_COMMITTED')
        self.assertEqual(m.query(K),'COMMITTED')
        self.assertEqual(m.query(K),'COMMITTED')
        self.assertEqual(set(m.records),{K})


if __name__ == '__main__':
    unittest.main(verbosity=2)
