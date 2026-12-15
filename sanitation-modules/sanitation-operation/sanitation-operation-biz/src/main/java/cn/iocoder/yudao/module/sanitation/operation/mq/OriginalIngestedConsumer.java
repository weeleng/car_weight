package cn.iocoder.yudao.module.sanitation.operation.mq;

import cn.iocoder.yudao.module.sanitation.event.api.message.OriginalIngestedMessage;
import cn.iocoder.yudao.module.sanitation.operation.service.weighing.WeighingProjectionService;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@Profile("(sanitation-test | eng002g13-test) & !prod & !production")
@ConditionalOnProperty(prefix="yudao.sanitation.ingest-relay", name="enabled", havingValue="true")
public final class OriginalIngestedConsumer {
    private final WeighingProjectionService business;
    private final ObjectMapper wire = new ObjectMapper().enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    public OriginalIngestedConsumer(WeighingProjectionService business) {
        this.business = business;
    }

    @RabbitListener(queues=OriginalIngestedMessage.QUEUE, containerFactory="sanitationIngressRabbitListenerContainerFactory")
    public void receive(Message delivery, Channel channel) throws IOException {
        long tag = delivery.getMessageProperties().getDeliveryTag();
        OriginalIngestedMessage wireMessage;
        try {
            if (!OriginalIngestedMessage.TYPE.equals(delivery.getMessageProperties().getType())
                    || delivery.getBody().length > 2048) {
                channel.basicReject(tag, false);
                return;
            }
            wireMessage = wire.readValue(delivery.getBody(), OriginalIngestedMessage.class);
            if (wireMessage == null) {
                channel.basicReject(tag, false);
                return;
            }
        } catch (com.fasterxml.jackson.core.JsonProcessingException invalid) {
            channel.basicReject(tag, false);
            return;
        }
        final WeighingProjectionService.Outcome outcome;
        try {
            outcome = business.consume(wireMessage);
        } catch (RuntimeException transientFailure) {
            channel.basicNack(tag, false, true);
            return;
        }
        if (outcome == WeighingProjectionService.Outcome.REFUSE) {
            channel.basicReject(tag, false);
        } else {
            // consume returns only after the durable business transaction or durable inbox lookup.
            channel.basicAck(tag, false);
        }
    }
}
