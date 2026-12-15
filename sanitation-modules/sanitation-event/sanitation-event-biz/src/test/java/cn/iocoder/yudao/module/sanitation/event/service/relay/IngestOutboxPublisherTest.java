package cn.iocoder.yudao.module.sanitation.event.service.relay;

import cn.iocoder.yudao.module.sanitation.event.api.message.OriginalIngestedMessage;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class IngestOutboxPublisherTest {
    @Test
    void doesNotTreatAbsentConfirmAsDelivery() {
        var rabbit = new RabbitTemplate() {
            @Override
            public void send(String exchange, String route, Message message, CorrelationData correlation) {
                assertEquals(MessageDeliveryMode.PERSISTENT, message.getMessageProperties().getDeliveryMode());
                assertEquals("ingest:1", message.getMessageProperties().getMessageId());
            }
        };
        var publisher = new IngestOutboxPublisher(rabbit, "exchange", "route", Duration.ofMillis(5));
        assertEquals(IngestOutboxPublisher.Result.TIMEOUT,
                publisher.publish(1, new OriginalIngestedMessage(1301, 2, "0".repeat(64))));
    }
}
