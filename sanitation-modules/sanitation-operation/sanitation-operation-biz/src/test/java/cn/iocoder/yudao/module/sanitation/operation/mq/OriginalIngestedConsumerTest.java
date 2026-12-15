package cn.iocoder.yudao.module.sanitation.operation.mq;

import cn.iocoder.yudao.module.sanitation.event.api.message.OriginalIngestedMessage;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class OriginalIngestedConsumerTest {
    @Test
    void rejectsMissingTenantBeforeBusinessWork() throws Exception {
        var rejected = new AtomicBoolean();
        var channel = (Channel) Proxy.newProxyInstance(Channel.class.getClassLoader(), new Class<?>[]{Channel.class},
                (proxy, method, args) -> {
                    assertEquals("basicReject", method.getName());
                    assertEquals(23L, args[0]);
                    assertEquals(false, args[1]);
                    rejected.set(true);
                    return null;
                });
        var props = new MessageProperties();
        props.setDeliveryTag(23);
        props.setType(OriginalIngestedMessage.TYPE);
        new OriginalIngestedConsumer(null).receive(new Message("{}".getBytes(StandardCharsets.UTF_8),props), channel);
        assertTrue(rejected.get());
    }
}
