"""Isolated SQLite candidate. SQLite locking and exact TEXT U64 differ from MySQL."""
from concurrent.futures import ThreadPoolExecutor
from contextlib import closing
from hashlib import sha256
from pathlib import Path
from threading import Barrier, Event
import os
import sqlite3
import subprocess
import sys
import tempfile
import unittest

SCHEMA = Path(__file__).with_name('sqlite.sql')


class Injected(Exception):
    pass


class Model:
    def __init__(self, path):
        self.path = path

    def connect(self):
        db = sqlite3.connect(self.path, timeout=12, isolation_level=None)
        db.execute('PRAGMA foreign_keys=ON')
        return db

    def read(self, sql, args=()):
        with closing(self.connect()) as db:
            return db.execute(sql, args).fetchall()

    def write(self, seq, raw=b'original', tenant='A', point=None, fence=1,
              admitted=None):
        if point == 'before':
            raise Injected(point)
        with closing(self.connect()) as db:
            db.execute('BEGIN IMMEDIATE')
            if db.execute('SELECT version,enabled FROM authorization').fetchone() != (fence,1):
                return 'REJECTED'
            hit = db.execute('SELECT a.id,a.tenant,o.payload FROM authority a JOIN original o '
                             'USING(id) WHERE issuer=? AND device=? AND epoch=? AND seq=?',
                             (b'LAB',b'DEV','0',str(seq))).fetchone()
            if hit:
                record, owner, original = hit
                if owner != tenant:
                    return 'HIDDEN'
                if raw == original:
                    return 'DUPLICATE_COMMITTED'
                db.execute('INSERT OR IGNORE INTO conflict VALUES(?,?)',(record,sha256(raw).digest()))
                db.commit()
                return 'CONFLICT'
            record=db.execute('INSERT INTO authority(issuer,device,epoch,seq,tenant,project,version) VALUES(?,?,?,?,?,?,?)',
                              (b'LAB',b'DEV','0',str(seq),tenant,'PROJECT',fence)).lastrowid
            if point=='identity':
                raise Injected(point)
            db.execute('INSERT INTO original VALUES(?,?,?)',(record,raw,sha256(raw).digest()))
            if point=='original':
                raise Injected(point)
            db.execute('INSERT INTO outbox(event,id) VALUES(?,?)',(f'event-{record}',record))
            if point=='outbox':
                raise Injected(point)
            if point=='process':
                os._exit(17)
            if point=='disconnect':
                db.close()
                return 'UNKNOWN'
            if admitted:
                admitted()
            db.commit()
            if point=='response':
                raise Injected(point)
            return 'COMMITTED'

    def counts(self):
        return self.read('SELECT (SELECT count(*) FROM authority),(SELECT count(*) FROM original),'
                         '(SELECT count(*) FROM outbox),(SELECT count(*) FROM authority a '
                         'LEFT JOIN original o USING(id) LEFT JOIN outbox b USING(id) WHERE o.id IS NULL OR b.id IS NULL)')[0]

    def consume(self,event,point=None):
        with closing(self.connect()) as db:
            db.execute('BEGIN IMMEDIATE')
            if not db.execute('INSERT OR IGNORE INTO inbox VALUES(?)',(event,)).rowcount:
                return 'DUPLICATE'
            db.execute('INSERT INTO effect(event) VALUES(?)',(event,))
            if point=='before_commit':
                raise Injected(point)
            db.commit()
            if point=='before_ack':
                raise Injected(point)
            return 'ACK'

    def claim(self, now):
        return self.read("UPDATE outbox SET state='CLAIMED',lease=lease+1,lease_until=?,attempts=attempts+1 "
                         "WHERE state='PENDING' OR (state='CLAIMED' AND lease_until<=?) RETURNING event,lease",
                         (now+5,now))

    def publish(self,event,lease):
        return self.read("UPDATE outbox SET state='PUBLISHED' WHERE event=? AND lease=? "
                         "AND state='CLAIMED' RETURNING event",(event,lease))

    def batch(self, items):
        if any(not allowed or not raw for _,raw,allowed,_ in items) or len({seq for seq,*_ in items}) != len(items):
            return 'REJECTED'
        results=[]
        for index,(seq,raw,_,point) in enumerate(items):
            try:
                status=self.write(seq,raw,point=point)
            except Injected:
                status='UNKNOWN'
            results.append((index,seq,status))
        return results


class Validation(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory(prefix='eng002g05cp04-')
        self.addCleanup(self.tmp.cleanup)
        self.m=Model(Path(self.tmp.name)/'synthetic.db')
        with closing(self.m.connect()) as db:
            db.executescript(SCHEMA.read_text())
            db.execute('PRAGMA journal_mode=WAL')

    def test_u64_global_key(self):
        for seq in (0,2**53-1,2**53,2**53+1,2**64-1):
            self.assertEqual(self.m.write(seq),'COMMITTED')
            self.assertEqual(self.m.read('SELECT seq FROM authority WHERE seq=?',(str(seq),)),[(str(seq),)])
        self.assertEqual(self.m.write(0,tenant='B'),'HIDDEN')
        self.m.read('CREATE TABLE counterexample(tenant TEXT,seq TEXT,UNIQUE(tenant,seq))')
        self.m.read("INSERT INTO counterexample VALUES('A','0'),('B','0')")
        self.assertEqual(self.m.read('SELECT count(*) FROM counterexample'),[(2,)])
        self.assertEqual(self.m.counts(),(5,5,5,0))

    def test_failure_points_and_connection(self):
        for n,point in enumerate(('before','identity','original','outbox')):
            with self.assertRaises(Injected):
                self.m.write(n,point=point)
            self.assertEqual(self.m.counts(),(0,0,0,0))
            print('FAULT',point,'independent-query',self.m.counts(),flush=True)
        self.assertEqual(self.m.write(4,point='disconnect'),'UNKNOWN')
        self.assertEqual(self.m.counts(),(0,0,0,0))
        child=subprocess.run([sys.executable,__file__,'crash',str(self.m.path)],check=False)
        self.assertEqual(child.returncode,17)
        self.assertEqual(self.m.counts(),(0,0,0,0))
        for point in ('disconnect','process'):
            print('FAULT',point,'independent-query',self.m.counts(),flush=True)
        with self.assertRaises(Injected):
            self.m.write(4,point='response')
        self.assertEqual(self.m.write(4),'DUPLICATE_COMMITTED')
        self.assertEqual(self.m.counts(),(1,1,1,0))
        print('FAULT response-after-commit independent-query',self.m.counts(),flush=True)

    def test_db_competition(self):
        for n in (2,10,50):
            for round_no in range(3):
                barrier=Barrier(n)
                def run(i):
                    barrier.wait(10)
                    return self.m.write(n*10+round_no, b'A' if i%2 else b'B')
                with ThreadPoolExecutor(n) as pool:
                    result=list(pool.map(run,range(n)))
                self.assertEqual(result.count('COMMITTED'),1)
                self.assertEqual(result.count('CONFLICT'),n//2)
                self.assertEqual(result.count('DUPLICATE_COMMITTED'),n//2-1)
            print('SQLITE COMPETITION independent connections',n,'rounds=3','commits=3','conflicts=',3*n//2,flush=True)
        self.assertEqual(self.m.counts(),(9,9,9,0))
        print('COMPETITION final authority,original,outbox,missing',self.m.counts(),flush=True)

    def test_fence(self):
        active=Event()
        with ThreadPoolExecutor(2) as pool:
            def revoke():
                active.set()
                self.m.read('UPDATE authorization SET version=2,enabled=0')
            jobs=[]
            def after_lock():
                jobs.append(pool.submit(revoke))
                self.assertTrue(active.wait(5))
            self.assertEqual(self.m.write(1,admitted=after_lock),'COMMITTED')
            jobs[0].result(timeout=12)
        self.assertEqual(self.m.write(2),'REJECTED')
        self.assertEqual(self.m.counts(),(1,1,1,0))

    def test_lease(self):
        self.m.write(0)
        barrier=Barrier(2)
        def claim(_):
            barrier.wait(5)
            return self.m.claim(0)
        with ThreadPoolExecutor(2) as pool:
            first=sum(pool.map(claim,range(2)),[])
        self.assertEqual(first,[('event-1',1)])
        self.assertFalse(self.m.claim(4))
        self.assertEqual(self.m.claim(5),[('event-1',2)])
        self.assertFalse(self.m.publish('event-1',1))
        self.assertEqual(self.m.publish('event-1',2),[('event-1',)])
        self.assertEqual(self.m.counts(),(1,1,1,0))

    def test_t2(self):
        with self.assertRaises(Injected):
            self.m.consume('logical',point='before_commit')
        self.assertEqual(self.m.read('SELECT count(*) FROM effect'),[(0,)])
        with self.assertRaises(Injected):
            self.m.consume('logical',point='before_ack')
        with ThreadPoolExecutor(4) as pool:
            self.assertEqual(list(pool.map(self.m.consume,['logical']*4)),['DUPLICATE']*4)
        self.assertEqual(self.m.read('SELECT count(*) FROM inbox'),[(1,)])
        self.assertEqual(self.m.read('SELECT count(*) FROM effect'),[(1,)])
        print('SQLITE T2 inbox=1 effects=1 redelivery=4',flush=True)

    def test_batch(self):
        for items in ([(1,b'',True,None)],[(1,b'A',False,None)],[(1,b'A',True,None),(1,b'B',True,None)]):
            self.assertEqual(self.m.batch(items),'REJECTED')
            self.assertEqual(self.m.counts(),(0,0,0,0))
        self.m.write(1,b'A')
        result=self.m.batch([(1,b'A',True,None),(2,b'B',True,'response'),(3,b'C',True,'outbox')])
        self.assertEqual(result,[(0,1,'DUPLICATE_COMMITTED'),(1,2,'UNKNOWN'),(2,3,'UNKNOWN')])
        self.assertEqual(self.m.counts(),(2,2,2,0))
        self.assertEqual(self.m.read("SELECT seq FROM authority WHERE seq='2'"),[('2',)])
        retry=self.m.batch([(3,b'C',True,None),(2,b'B',True,None),(1,b'A',True,None)])
        self.assertEqual(retry,[(0,3,'COMMITTED'),(1,2,'DUPLICATE_COMMITTED'),(2,1,'DUPLICATE_COMMITTED')])
        self.assertEqual(self.m.counts(),(3,3,3,0))
        print('SQLITE BATCH final authority,original,outbox,missing',self.m.counts(),flush=True)


if __name__=='__main__':
    if len(sys.argv)>1 and sys.argv[1]=='crash':
        Model(sys.argv[2]).write(5,point='process')
    unittest.main(verbosity=2)
