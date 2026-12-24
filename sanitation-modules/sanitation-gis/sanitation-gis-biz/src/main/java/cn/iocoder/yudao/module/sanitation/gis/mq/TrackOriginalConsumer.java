package cn.iocoder.yudao.module.sanitation.gis.mq;

import cn.iocoder.yudao.module.sanitation.event.api.message.OriginalIngestedMessage;
import cn.iocoder.yudao.module.sanitation.event.api.message.TrackIngestRoute;
import cn.iocoder.yudao.module.sanitation.gis.service.TrackProjectionService;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.*;
import com.rabbitmq.client.Channel;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import java.io.IOException;

@Component
@Profile("sanitation-test & !prod & !production")
@ConditionalOnExpression("${yudao.sanitation.track-test.enabled:false} && ${yudao.sanitation.ingest-relay.enabled:false}")
public final class TrackOriginalConsumer {
    private final TrackProjectionService projection;
    private final ObjectMapper wire=new ObjectMapper().enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    public TrackOriginalConsumer(TrackProjectionService projection) { this.projection=projection; }

    @RabbitListener(queues=TrackIngestRoute.QUEUE, containerFactory="sanitationIngressRabbitListenerContainerFactory",
            concurrency="2")
    public void receive(Message message,Channel channel) throws IOException {
        long tag=message.getMessageProperties().getDeliveryTag();
        if (!OriginalIngestedMessage.TYPE.equals(message.getMessageProperties().getType())
                || message.getBody().length==0 || message.getBody().length>2048) {
            channel.basicReject(tag,false);
            return;
        }
        final OriginalIngestedMessage identity;
        try {
            identity=wire.readValue(message.getBody(),OriginalIngestedMessage.class);
        } catch (com.fasterxml.jackson.core.JsonProcessingException invalid) {
            channel.basicReject(tag,false);
            return;
        }
        if (identity==null) {
            channel.basicReject(tag,false);
            return;
        }
        final TrackProjectionService.Outcome outcome;
        try {
            outcome=projection.consume(identity);
        } catch (Exception transientFailure) {
            channel.basicNack(tag,false,true);
            return;
        }
        if (outcome==TrackProjectionService.Outcome.ACK) channel.basicAck(tag,false);
        else channel.basicReject(tag,false);
    }
}
