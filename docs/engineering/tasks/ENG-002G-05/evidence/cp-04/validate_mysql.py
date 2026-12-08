"""MySQL 8.4 candidate checks against the lab loopback only."""
from collections import Counter
from concurrent.futures import ThreadPoolExecutor
from hashlib import sha256
from multiprocessing import get_context
from pathlib import Path
from threading import Barrier
import os
import unittest
import pymysql


def connect(autocommit=False):
    return pymysql.connect(host='127.0.0.1',port=23384,user='cp04_lab',
        password=os.environ['CP04_MYSQL_PASSWORD'],database='cp04_synthetic',
        autocommit=autocommit,connect_timeout=3,read_timeout=20)


def query(sql, args=()):
    with connect(True) as db, db.cursor() as c:
        c.execute(sql,args)
        return c.fetchall()


def write(seq, raw=b'A', tenant=b'A', isolation='REPEATABLE READ'):
    with connect() as db, db.cursor() as c:
        c.execute('SET SESSION TRANSACTION ISOLATION LEVEL '+isolation)
        try:
            c.execute('INSERT INTO authority(issuer,device_uid,epoch,event_seq,tenant,project,auth_version,committed_at_utc) '
                      "VALUES('LAB','DEV',0,%s,%s,'PROJECT',1,UTC_TIMESTAMP(3))",(seq,tenant))
        except pymysql.err.IntegrityError as error:
            if error.args[0]!=1062:
                raise
            db.rollback()
            c.execute('SELECT tenant,payload FROM authority JOIN original ON record_id=id WHERE event_seq=%s',(seq,))
            owner,stored=c.fetchone()
            return 'HIDDEN' if owner!=tenant else ('DUPLICATE' if stored==raw else 'CONFLICT')
        record=c.lastrowid
        c.execute('INSERT INTO original VALUES(%s,%s,%s)',(record,raw,sha256(raw).digest()))
        c.execute("INSERT INTO outbox(event_id,record_id,kind,version,payload,created_at,state) "
                  "VALUES(%s,%s,'INGESTED',1,'LAB',UTC_TIMESTAMP(3),'PENDING')",(f'e-{record}',record))
        db.commit()
        return 'NEW'


def competitor(sync, output):
    sync.wait(10)
    output.put(write(51000))


class Mysql(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        for table in ('inbox','conflict_evidence','authorization','outbox','original','authority'):
            query('DROP TABLE IF EXISTS '+table)
        source=Path(__file__).with_name('mysql-candidate.sql').read_text()
        statements='\n'.join(line for line in source.splitlines() if not line.startswith('--'))
        for statement in statements.split(';'):
            sql=statement.strip()
            if sql:
                query(sql)
        print('MYSQL',query('SELECT VERSION(),@@transaction_isolation,@@innodb_flush_log_at_trx_commit'),flush=True)

    def test_precision_and_global_key(self):
        for seq in (0,2**53-1,2**53,2**53+1,2**64-1):
            self.assertEqual(write(seq),'NEW')
            self.assertEqual(query('SELECT event_seq FROM authority WHERE event_seq=%s',(seq,)),((seq,),))
        self.assertEqual(write(0,tenant=b'B'),'HIDDEN')
        with self.assertRaises(pymysql.err.DataError):
            write(2**64)
        print('MYSQL U64 roundtrips=5 overflow=rejected cross-tenant=hidden',flush=True)

    def test_threads(self):
        for n,scenario,level,base in ((2,'same','READ COMMITTED',1000),(10,'same','REPEATABLE READ',2000),
                (50,'same','REPEATABLE READ',3000),(10,'conflict','READ COMMITTED',4000),
                (10,'distinct','REPEATABLE READ',5000)):
            outcomes=Counter()
            for round_no in range(20):
                sync=Barrier(n)
                def worker(i):
                    sync.wait(10)
                    seq=base+round_no*n+(i if scenario=='distinct' else 0)
                    raw=b'B' if scenario=='conflict' and i%2 else b'A'
                    return write(seq,raw,isolation=level)
                with ThreadPoolExecutor(n) as p:
                    current=Counter(p.map(worker,range(n)))
                self.assertEqual(current['NEW'],n if scenario=='distinct' else 1)
                self.assertEqual(current['CONFLICT'],n//2 if scenario=='conflict' else 0)
                outcomes.update(current)
            print('MYSQL COMPETITION',n,scenario,level,'rounds=20',outcomes,flush=True)

    def test_processes(self):
        ctx=get_context('spawn')
        sync,out=ctx.Barrier(2),ctx.Queue()
        procs=[ctx.Process(target=competitor,args=(sync,out)) for _ in range(2)]
        for proc in procs:
            proc.start()
        for proc in procs:
            proc.join(20)
            if proc.is_alive():
                proc.terminate()
                proc.join()
            self.assertEqual(proc.exitcode,0)
        self.assertEqual(sorted([out.get(timeout=3),out.get(timeout=3)]),['DUPLICATE','NEW'])
        print('MYSQL PROCESSES units=2 rounds=1 outcomes=DUPLICATE,NEW',flush=True)

    def test_z_reconcile(self):
        counts=query('SELECT (SELECT COUNT(*) FROM authority),(SELECT COUNT(*) FROM original),'
                     '(SELECT COUNT(*) FROM outbox),(SELECT COUNT(*) FROM authority a '
                     'LEFT JOIN original o ON a.id=o.record_id LEFT JOIN outbox b ON a.id=b.record_id '
                     'WHERE o.record_id IS NULL OR b.record_id IS NULL)')[0]
        print('MYSQL FINAL identity,original,outbox,missing',counts,flush=True)
        self.assertEqual(counts,(counts[0],counts[0],counts[0],0))


if __name__=='__main__':
    unittest.main(verbosity=2)
