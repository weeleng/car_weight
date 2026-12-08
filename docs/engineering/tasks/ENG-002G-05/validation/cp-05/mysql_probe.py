"""Protocol-aware fault injection for the isolated, unencrypted loopback MySQL lab."""
from concurrent.futures import ThreadPoolExecutor
from hashlib import sha256
import os
from pathlib import Path
from socket import create_connection
from socketserver import BaseRequestHandler, ThreadingTCPServer
from threading import Barrier, Thread
import unittest
import pymysql

PORT = 23385


def db(port=PORT, auto=False):
    return pymysql.connect(host='127.0.0.1', port=port, user='cp05_lab',
        password=os.environ['CP05_MYSQL_PASSWORD'], database='cp05_synthetic',
        autocommit=auto, connect_timeout=3, read_timeout=8, write_timeout=8,
        ssl_disabled=True)


def query(sql, args=()):
    with db(auto=True) as conn, conn.cursor() as cur:
        cur.execute(sql, args)
        return cur.fetchall()


def packet(sock):
    def read(n):
        data = b''
        while len(data) < n:
            chunk = sock.recv(n-len(data))
            if not chunk:
                raise EOFError
            data += chunk
        return data
    head = read(4)
    return head + read(int.from_bytes(head[:3], 'little'))


class Fault(BaseRequestHandler):
    def handle(self):
        try:
            with create_connection(('127.0.0.1', PORT), timeout=8) as upstream:
                self.request.sendall(packet(upstream))
                upstream.sendall(packet(self.request))
                authentication = packet(upstream)
                self.request.sendall(authentication)
                if authentication[4:6] == b'\x01\x03':
                    authentication = packet(upstream)
                    self.request.sendall(authentication)
                assert authentication[4] == 0, 'lab user must use cached authentication'
                while True:
                    cmd = packet(self.request)
                    if cmd[4:5] == b'\x01':
                        break
                    assert cmd[4:5] == b'\x03', 'fixture uses only command queries'
                    commit = cmd[5:].strip().upper() == b'COMMIT'
                    if commit and self.server.mode == 'before':
                        self.server.observed = 'COM_QUERY COMMIT intercepted; not forwarded'
                        break
                    upstream.sendall(cmd)
                    reply = packet(upstream)
                    if commit:
                        assert reply[4] == 0, 'server response was not MySQL OK'
                        self.server.observed = 'COM_QUERY COMMIT forwarded; server OK intercepted; zero OK bytes forwarded'
                        break
                    assert reply[4] == 0, 'fixture proxy only forwards single-packet query results'
                    self.request.sendall(reply)
        except EOFError:
            return


def write(conn, seq, raw=b'LAB', tenant=b'A'):
    with conn.cursor() as cur:
        cur.execute('SELECT 1') if conn.port == PORT else None
        try:
            cur.execute("INSERT INTO authority(issuer,device_uid,epoch,event_seq,tenant,project,auth_version,committed_at_utc) "
                        "VALUES('LAB','DEV',0,%s,%s,'P',1,UTC_TIMESTAMP(3))",(seq,tenant))
        except pymysql.err.IntegrityError as err:
            if err.args[0] != 1062:
                raise
            conn.rollback()
            cur.execute('SELECT tenant,payload FROM authority JOIN original ON id=record_id WHERE event_seq=%s',(seq,))
            owner, saved = cur.fetchone()
            return 'HIDDEN' if owner != tenant else ('DUPLICATE_COMMITTED' if saved==raw else 'CONFLICT')
        record=cur.lastrowid
        cur.execute('INSERT INTO original VALUES(%s,%s,%s)',(record,raw,sha256(raw).digest()))
        cur.execute("INSERT INTO outbox(event_id,record_id,kind,version,payload,created_at,state) "
                    "VALUES(%s,%s,'INGESTED',1,%s,UTC_TIMESTAMP(3),'PENDING')",(f'event-{record}',record,raw))
    conn.commit()
    return 'COMMITTED'


def authoritative(seq):
    return query('SELECT a.id,o.payload,o.digest,b.event_id FROM authority a '
                 'JOIN original o ON o.record_id=a.id JOIN outbox b ON b.record_id=a.id '
                 'WHERE a.event_seq=%s',(seq,))


class Probe(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        # Prime the server's caching_sha2_password fast path before proxy connection.
        print('MYSQL',query('SELECT VERSION(), @@transaction_isolation, @@innodb_flush_log_at_trx_commit'),flush=True)
        schema=Path(__file__).resolve().parents[2]/'evidence/cp-04/mysql-candidate.sql'
        for table in ('inbox','conflict_evidence','authorization','outbox','original','authority'):
            query('DROP TABLE IF EXISTS '+table)
        source='\n'.join(x for x in schema.read_text().splitlines() if not x.startswith('--'))
        for statement in source.split(';'):
            if statement.strip():
                query(statement)
        query('INSERT INTO authorization VALUES(1,1,1),(2,1,1)')

    def test_commit_path(self):
        for mode,offset in [('before',100),('after',200)]:
            with ThreadingTCPServer(('127.0.0.1',0),Fault) as proxy:
                proxy.mode=mode
                server=Thread(target=proxy.serve_forever,daemon=True)
                server.start()
                try:
                    for n in range(10):
                        seq=offset+n
                        with self.assertRaises(pymysql.err.OperationalError) as caught:
                            with db(proxy.server_address[1]) as connection:
                                write(connection,seq)
                        self.assertEqual(caught.exception.args[0],2013)
                        emitted={'status':'UNKNOWN'}
                        self.assertNotIn('recordId',emitted)
                        observed=authoritative(seq)
                        self.assertEqual(bool(observed),mode=='after')
                        print('PROXY',mode,seq,proxy.observed,'client=2013',emitted,
                              'authoritative=',[(r[0],r[2].hex(),r[3].decode()) for r in observed],flush=True)
                        with db() as direct:
                            self.assertEqual(write(direct,seq),'DUPLICATE_COMMITTED' if observed else 'COMMITTED')
                        with db() as direct:
                            self.assertEqual(write(direct,seq,b'alternate'),'CONFLICT')
                        final=authoritative(seq)
                        self.assertEqual(len(final),1)
                        self.assertEqual(final[0][2],sha256(b'LAB').digest())
                        if observed:
                            self.assertEqual(observed,final)
                finally:
                    proxy.shutdown()
                    server.join()

    def test_deadlock_and_timeout(self):
        sync=Barrier(2)
        def competing(first,second):
            with db() as conn, conn.cursor() as cur:
                cur.execute('UPDATE authorization SET version=version+1 WHERE scope_id=%s',(first,))
                sync.wait(6)
                try:
                    cur.execute('UPDATE authorization SET version=version+1 WHERE scope_id=%s',(second,))
                    conn.commit()
                    return 0
                except pymysql.err.OperationalError as err:
                    conn.rollback()
                    return err.args[0]
        with ThreadPoolExecutor(2) as executor:
            results=[executor.submit(competing,1,2),executor.submit(competing,2,1)]
            self.assertEqual(sorted(f.result(12) for f in results),[0,1213])
        with db() as first, db() as second, first.cursor() as a, second.cursor() as b:
            a.execute('UPDATE authorization SET enabled=1 WHERE scope_id=1')
            b.execute('SET SESSION innodb_lock_wait_timeout=1')
            with self.assertRaises(pymysql.err.OperationalError) as caught:
                b.execute('UPDATE authorization SET enabled=0 WHERE scope_id=1')
            self.assertEqual(caught.exception.args[0],1205)
            second.rollback()
            first.rollback()
        query('UPDATE authorization SET enabled=1 WHERE scope_id=1')
        print('MYSQL actual 1213 and 1205; transactions rolled back and independent retry succeeded',flush=True)

    def test_fence(self):
        from threading import Event
        query('UPDATE authorization SET version=1,enabled=1 WHERE scope_id=1')
        def revoke():
            query('UPDATE authorization SET version=2,enabled=0 WHERE scope_id=1')
        def entry(seq, started=None):
            with db() as conn, conn.cursor() as cur:
                cur.execute('SELECT version,enabled FROM authorization WHERE scope_id=1 FOR UPDATE')
                if cur.fetchone() != (1,1):
                    conn.rollback()
                    return 'REJECTED'
                if started:
                    started.wait(5)
                return write(conn,seq)
        for n in range(20):
            query('UPDATE authorization SET version=1,enabled=1 WHERE scope_id=1')
            with ThreadPoolExecutor(1) as pool:
                locked=Event()
                def attempt():
                    locked.set()
                    revoke()
                with db() as conn, conn.cursor() as cur:
                    cur.execute('SELECT version,enabled FROM authorization WHERE scope_id=1 FOR UPDATE')
                    self.assertEqual(cur.fetchone(),(1,1))
                    future=pool.submit(attempt)
                    self.assertTrue(locked.wait(5))
                    self.assertEqual(write(conn,300+n),'COMMITTED')
                    future.result(10)
                self.assertEqual(entry(400+n),'REJECTED')
                self.assertFalse(authoritative(400+n))
                self.assertTrue(authoritative(300+n))
        print('MYSQL full candidate entry denied after revocation=20, writer holding fence committed=20',flush=True)


if __name__=='__main__':
    unittest.main(verbosity=2)
