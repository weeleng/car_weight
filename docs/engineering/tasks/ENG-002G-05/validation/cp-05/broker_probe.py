"""RabbitMQ durable single-node recovery and AMQP Confirm-path injection."""
from contextlib import contextmanager
import os
import socket
from socketserver import BaseRequestHandler, ThreadingTCPServer
import struct
import subprocess
from threading import Thread
import time
import unittest
import pika

PORT=25675
NAME='eng002g05cp05-rabbit-1'
DOCKER=['docker','--host=unix:///var/run/docker.sock']
QUEUE='eng002g05cp05-durable'
EXCHANGE='eng002g05cp05-direct'


def connect(port=PORT):
    return pika.BlockingConnection(pika.ConnectionParameters('127.0.0.1',port,heartbeat=0,
        credentials=pika.PlainCredentials('cp05_lab',os.environ['CP05_RABBIT_PASSWORD']),
        connection_attempts=1,socket_timeout=3,stack_timeout=5,blocked_connection_timeout=3))


def prepare(channel):
    channel.exchange_declare(EXCHANGE,'direct',durable=True)
    channel.queue_declare(QUEUE,durable=True,arguments={'x-queue-type':'classic'})
    channel.queue_bind(QUEUE,EXCHANGE,'events')


def publish(channel,event,route='events'):
    channel.basic_publish(EXCHANGE,route,b'SYNTHETIC',
                          pika.BasicProperties(message_id=event,delivery_mode=2),mandatory=True)


class DropConfirm(BaseRequestHandler):
    def handle(self):
        with socket.create_connection(('127.0.0.1',PORT),timeout=6) as upstream:
            def outbound():
                try:
                    while data:=self.request.recv(65536):
                        upstream.sendall(data)
                except OSError:
                    pass
                finally:
                    try:
                        upstream.shutdown(socket.SHUT_WR)
                    except OSError:
                        pass

            def read(n):
                payload=b''
                while len(payload)<n:
                    chunk=upstream.recv(n-len(payload))
                    if not chunk:
                        raise EOFError
                    payload+=chunk
                return payload

            thread=Thread(target=outbound,daemon=True)
            thread.start()
            try:
                while True:
                    header=read(7)
                    kind,channel,length=struct.unpack('!BHI',header)
                    body=read(length+1)
                    if kind==1 and channel and body[:4]==struct.pack('!HH',60,80):
                        self.server.dropped+=1
                        print('AMQP proxy observed server Basic.Ack; zero confirm-frame bytes forwarded',flush=True)
                        break
                    self.request.sendall(header+body)
            except EOFError:
                pass
            finally:
                self.request.shutdown(socket.SHUT_RDWR)
                thread.join(2)


@contextmanager
def proxy():
    with ThreadingTCPServer(('127.0.0.1',0),DropConfirm) as server:
        server.dropped=0
        thread=Thread(target=server.serve_forever,daemon=True)
        thread.start()
        try:
            yield server
        finally:
            server.shutdown()
            thread.join()


def control(command,*args):
    subprocess.run(DOCKER+[command,*args,NAME],check=True)


def boot():
    control('start')
    for attempt in range(30):
        try:
            return connect()
        except pika.exceptions.AMQPError as error:
            print('Rabbit startup retry',attempt,type(error).__name__,flush=True)
            time.sleep(1)
    raise RuntimeError('Broker did not recover')


class Recovery(unittest.TestCase):
    def test_confirm_loss_crash_and_durable_recovery(self):
        with connect() as connection:
            print('RABBIT',connection._impl.server_properties['version'],flush=True)
            channel=connection.channel()
            prepare(channel)
            channel.confirm_delivery()
            publish(channel,'confirmed-before-crash')
            with self.assertRaises(pika.exceptions.UnroutableError):
                publish(channel,'unroutable','missing')
        with proxy() as server:
            with self.assertRaises(pika.exceptions.StreamLostError):
                with connect(server.server_address[1]) as connection:
                    channel=connection.channel()
                    channel.confirm_delivery()
                    publish(channel,'confirm-intercepted')
            self.assertEqual(server.dropped,1)
        volume=lambda: subprocess.check_output(DOCKER+['inspect','--format','{{range .Mounts}}{{.Name}} {{end}}',NAME],text=True).strip()
        before=volume()
        control('kill','--signal','KILL')
        with self.assertRaises(pika.exceptions.AMQPConnectionError):
            connect()
        with boot() as connection:
            self.assertEqual(volume(),before)
            self.assertIn('eng002g05cp05_rabbit_data',before)
            channel=connection.channel()
            prepare(channel)
            channel.confirm_delivery()
            publish(channel,'confirm-intercepted')
            expected=['confirmed-before-crash','confirm-intercepted','confirm-intercepted']
            observed=[]
            for _ in expected:
                method,properties,_=channel.basic_get(QUEUE,auto_ack=False)
                self.assertIsNotNone(method)
                observed.append(properties.message_id)
                channel.basic_ack(method.delivery_tag)
            self.assertEqual(observed,expected)
            self.assertIsNone(channel.basic_get(QUEUE,auto_ack=False)[0])
            print('RABBIT restart mount',before,'confirmed and lost-confirm persistent delivery IDs:',observed,flush=True)
        control('stop')
        with self.assertRaises(pika.exceptions.AMQPConnectionError):
            connect()
        with boot() as connection:
            channel=connection.channel()
            channel.confirm_delivery()
            publish(channel,'retry-after-stop')
            method,properties,_=channel.basic_get(QUEUE,auto_ack=False)
            self.assertEqual(properties.message_id,'retry-after-stop')
            channel.close()
            second=connection.channel()
            method,properties,_=second.basic_get(QUEUE,auto_ack=False)
            self.assertTrue(method.redelivered)
            self.assertEqual(properties.message_id,'retry-after-stop')
            second.basic_ack(method.delivery_tag)
            print('RABBIT orderly stop/start plus unacked channel close redelivery',flush=True)


if __name__=='__main__':
    unittest.main(verbosity=2)
