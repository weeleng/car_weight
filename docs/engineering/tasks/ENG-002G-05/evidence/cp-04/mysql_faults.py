"""Independent MySQL fault checks using the pre-created lab schema."""
from concurrent.futures import ThreadPoolExecutor
from hashlib import sha256
from threading import Event
import os
import subprocess
import sys
import unittest

import pymysql
from validate_mysql import connect, query, write


def insert(db, seq, step):
    with db.cursor() as c:
        c.execute("INSERT INTO authority(issuer,device_uid,epoch,event_seq,tenant,project,auth_version,committed_at_utc) "
                  "VALUES('LAB','DEV',0,%s,'A','PROJECT',1,UTC_TIMESTAMP(3))",(seq,))
        record=c.lastrowid
        if step>=2:
            c.execute('INSERT INTO original VALUES(%s,%s,%s)',(record,b'A',sha256(b'A').digest()))
        if step>=3:
            c.execute("INSERT INTO outbox(event_id,record_id,kind,version,payload,created_at,state) "
                      "VALUES(%s,%s,'INGESTED',1,'LAB',UTC_TIMESTAMP(3),'PENDING')",(f'e-{record}',record))


def check(seq):
    return query('SELECT COUNT(a.id),COUNT(o.record_id),COUNT(b.record_id) FROM authority a '
                 'LEFT JOIN original o ON a.id=o.record_id LEFT JOIN outbox b ON o.record_id=b.record_id '
                 'WHERE a.event_seq=%s',(seq,))[0]


class Faults(unittest.TestCase):
    def test_faults(self):
        self.assertEqual(check(60000),(0,0,0))
        for step in (1,2,3):
            seq=60000+step
            with connect() as db:
                insert(db,seq,step)
                self.assertEqual(check(seq),(0,0,0))
                db.rollback()
            self.assertEqual(check(seq),(0,0,0))
            print('MYSQL_ROLLBACK step',step,check(seq),flush=True)
        with connect() as db:
            insert(db,60004,3)
            db.commit()
        self.assertEqual(check(60004),(1,1,1))
        self.assertEqual(write(60004),'DUPLICATE')
        db=connect()
        insert(db,60005,3)
        db.close()
        self.assertEqual(check(60005),(0,0,0))
        self.assertEqual(write(60005),'NEW')
        child=subprocess.run([sys.executable,__file__,'crash'],check=False)
        self.assertEqual(child.returncode,17)
        self.assertEqual(check(60006),(0,0,0))
        print('MYSQL disconnect-before-commit recovered=',check(60005),'process-exit=',check(60006),
              'discarded-response=',check(60004),flush=True)

    def test_rollback_unique_race_and_lock_timeout(self):
        with connect() as first, ThreadPoolExecutor(1) as pool:
            insert(first,60007,3)
            started=Event()
            def timed():
                with connect() as second, second.cursor() as c:
                    c.execute('SET SESSION innodb_lock_wait_timeout=1')
                    started.set()
                    with self.assertRaises(pymysql.err.OperationalError) as error:
                        insert(second,60007,3)
                    self.assertEqual(error.exception.args[0],1205)
                    second.rollback()
            future=pool.submit(timed)
            self.assertTrue(started.wait(5))
            future.result(timeout=10)
            first.rollback()
        self.assertEqual(check(60007),(0,0,0))
        self.assertEqual(write(60007),'NEW')
        self.assertEqual(check(60007),(1,1,1))
        print('MYSQL real lock wait timeout=1205 rollback/retry',check(60007),flush=True)

    def test_authorization_fence(self):
        query('INSERT INTO authorization VALUES(1,1,1)')
        active=Event()
        with connect() as db, db.cursor() as cursor, ThreadPoolExecutor(1) as pool:
            cursor.execute('SELECT version,enabled FROM authorization WHERE scope_id=1 FOR UPDATE')
            self.assertEqual(cursor.fetchone(),(1,1))
            insert(db,60008,3)
            def revoke():
                with connect() as peer, peer.cursor() as c:
                    active.set()
                    c.execute('UPDATE authorization SET version=2,enabled=0 WHERE scope_id=1')
                    peer.commit()
            future=pool.submit(revoke)
            self.assertTrue(active.wait(5))
            db.commit()
            future.result(timeout=12)
        with connect() as db, db.cursor() as cursor:
            cursor.execute('SELECT version,enabled FROM authorization WHERE scope_id=1 FOR UPDATE')
            self.assertEqual(cursor.fetchone(),(2,0))
            db.rollback()
        self.assertEqual(check(60008),(1,1,1))
        self.assertEqual(check(60009),(0,0,0))
        print('MYSQL fence ingest-first committed; revoke-first denied',flush=True)

    def test_z_reconcile(self):
        counts=query('SELECT (SELECT COUNT(*) FROM authority),(SELECT COUNT(*) FROM original),'
                     '(SELECT COUNT(*) FROM outbox),(SELECT COUNT(*) FROM authority a LEFT JOIN original o '
                     'ON a.id=o.record_id LEFT JOIN outbox b ON a.id=b.record_id WHERE o.record_id IS NULL OR b.record_id IS NULL)')[0]
        print('MYSQL AFTER FAULTS identity,original,outbox,missing',counts,flush=True)
        self.assertEqual(counts,(counts[0],counts[0],counts[0],0))


if __name__=='__main__':
    if len(sys.argv)>1 and sys.argv[1]=='crash':
        with connect() as db:
            insert(db,60006,3)
            os._exit(17)
    unittest.main(verbosity=2)
