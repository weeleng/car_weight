"""Real loopback RabbitMQ. SQLite remains the candidate T1/T2 store."""
import os
from pathlib import Path
import tempfile
import unittest

import pika

from validate import Model, SCHEMA


def broker(port=25674):
    return pika.BlockingConnection(pika.ConnectionParameters('127.0.0.1',port,
        credentials=pika.PlainCredentials('cp04_lab',os.environ['CP04_RABBIT_PASSWORD']),
        connection_attempts=1,socket_timeout=3,blocked_connection_timeout=3))


class Broker(unittest.TestCase):
    def test_confirm_unroutable_replay_and_consumer_disconnect(self):
        with tempfile.TemporaryDirectory(prefix='eng002g05cp04-broker-') as directory:
            model=Model(Path(directory)/'synthetic.db')
            db=model.connect()
            try:
                db.executescript(SCHEMA.read_text())
            finally:
                db.close()
            self.assertEqual(model.write(1),'COMMITTED')
            (event,old_lease),=model.claim(0)
            with broker() as connection:
                print('BROKER version=',connection._impl.server_properties['version'],flush=True)
                channel=connection.channel()
                queue=channel.queue_declare(queue='',exclusive=True).method.queue
                channel.confirm_delivery()
                props=pika.BasicProperties(message_id=event,delivery_mode=2)
                with self.assertRaises(pika.exceptions.UnroutableError):
                    channel.basic_publish('','cp04-no-such-route',b'SYNTHETIC',props,mandatory=True)
                channel.basic_publish('',queue,b'SYNTHETIC',props,mandatory=True)
                # Confirm was obtained. Simulate Relay exiting before updating its SQL row.
                self.assertEqual(model.read('SELECT state FROM outbox'),[('CLAIMED',)])
                with broker() as restarted:
                    relay=restarted.channel()
                    relay.confirm_delivery()
                    (retry_event,new_lease),=model.claim(5)
                    self.assertEqual(retry_event,event)
                    relay.basic_publish('',queue,b'SYNTHETIC',props,mandatory=True)
                    self.assertEqual(model.publish(event,new_lease),[(event,)])
                    self.assertFalse(model.publish(event,old_lease))
                first=connection.channel()
                method,received,_=first.basic_get(queue,auto_ack=False)
                self.assertEqual(received.message_id,event)
                self.assertEqual(model.consume(event),'ACK')
                first.close()  # actual channel closure before consumer ACK
                second=connection.channel()
                flags=[]
                for _ in range(2):
                    method,received,_=second.basic_get(queue,auto_ack=False)
                    self.assertEqual(received.message_id,event)
                    flags.append(method.redelivered)
                    self.assertEqual(model.consume(event),'DUPLICATE')
                    second.basic_ack(method.delivery_tag)
                self.assertIn(True,flags)
                self.assertIsNone(second.basic_get(queue,auto_ack=False)[0])
            self.assertEqual(model.counts(),(1,1,1,0))
            self.assertEqual(model.read('SELECT count(*) FROM effect'),[(1,)])
            print('BROKER confirms=2 unroutable=1 redelivery_flags=',flags,'effects=1',flush=True)


if __name__=='__main__':
    unittest.main(verbosity=2)
