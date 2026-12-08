"""Two loopback HTTP services and independent synthetic terminal processes."""
import base64
from contextlib import contextmanager
from hashlib import sha256
import hmac
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json
import secrets
import subprocess
import sys
from threading import Thread
from urllib.request import Request, urlopen

from mysql_probe import authoritative, db, write


def post(url, body, header=None):
    req=Request(url,body,{'Content-Type':'application/json',**(header or {})})
    with urlopen(req,timeout=5) as result:
        return json.load(result)


def send(self, value):
    payload=json.dumps(value).encode()
    self.send_response(200)
    self.send_header('Content-Type','application/json')
    self.send_header('Content-Length',str(len(payload)))
    self.end_headers()
    self.wfile.write(payload)


@contextmanager
def serve(handler):
    with ThreadingHTTPServer(('127.0.0.1',0),handler) as server:
        thread=Thread(target=server.serve_forever,daemon=True)
        thread.start()
        try:
            yield f'http://127.0.0.1:{server.server_port}'
        finally:
            server.shutdown()
            thread.join()


def main():
    secret=secrets.token_bytes(32)
    def signature(body):
        return hmac.digest(secret,body,'sha256').hex()
    class Ingest(BaseHTTPRequestHandler):
        def do_POST(self):
            body=self.rfile.read(int(self.headers['Content-Length']))
            if not hmac.compare_digest(self.headers.get('X-Lab-Context',''),signature(body)):
                send(self,{'status':'REJECTED'})
                return
            event=json.loads(body)
            source=event['identity']
            assert source['issuer']=='LAB' and source['deviceUid']=='DEV' and source['epoch']=='0'
            seq=int(source['eventSeq'])
            if event.get('query'):
                rows=authoritative(seq)
                send(self,{'status':'COMMITTED','recordId':str(rows[0][0])} if rows else {'status':'UNKNOWN'})
                return
            raw=base64.b64decode(event['original']['base64'],validate=True)
            if sha256(raw).hexdigest()!=event['original']['sha256']:
                send(self,{'status':'REJECTED'})
                return
            with db() as conn:
                result=write(conn,seq,raw)
            send(self,{'status':result})
    with serve(Ingest) as ingest:
        class Gateway(BaseHTTPRequestHandler):
            def do_POST(self):
                body=self.rfile.read(int(self.headers['Content-Length']))
                send(self,post(ingest,body,{'X-Lab-Context':signature(body)}))
        with serve(Gateway) as gateway:
            def invoke(terminal,raw,expected):
                run=subprocess.run([sys.executable,__file__,'terminal',gateway,terminal,raw],
                                   check=True,capture_output=True,text=True)
                result=json.loads(run.stdout)
                assert result['status']==expected,(terminal,result)
                print('HTTP',terminal,result,flush=True)
            invoke('PAD','original','COMMITTED')
            invoke('ANDROID','original','DUPLICATE_COMMITTED')
            invoke('ANDROID','conflict','CONFLICT')
            invoke('PAD','query','COMMITTED')
            assert post(ingest,b'{}',{'X-Lab-Context':'forged'})=={'status':'REJECTED'}
            rows=authoritative(2**64-1)
            assert len(rows)==1 and rows[0][1]==b'original'
            print('HTTP independent terminal processes, Gateway/INGEST loopback, MySQL T1; internal forged context rejected')


if __name__=='__main__':
    if len(sys.argv)>1:
        _,_,url,terminal,value=sys.argv
        raw=value.encode()
        event={'identity':{'issuer':'LAB','deviceUid':'DEV','epoch':'0','eventSeq':str(2**64-1)},
               'requestId':terminal,'original':{'base64':base64.b64encode(raw).decode(),'sha256':sha256(raw).hexdigest()},
               'query':value=='query'}
        print(json.dumps(post(url,json.dumps(event).encode())))
    else:
        main()
