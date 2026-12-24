package cn.iocoder.yudao.module.sanitation.event.service.relay;

import cn.iocoder.yudao.module.sanitation.event.api.message.OriginalIngestedMessage;
import cn.iocoder.yudao.module.sanitation.event.api.message.TrackIngestRoute;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.time.Duration;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class IngestOutboxPublisher {
    public enum Result { CONFIRMED, UNROUTABLE, NACKED, TIMEOUT, TRANSPORT_FAILURE, INVALID_MESSAGE }
    private final RabbitTemplate rabbit;
    private final String exchange;
    private final String route;
    private final Duration timeout;
    private final ObjectMapper json = new ObjectMapper();

    public IngestOutboxPublisher(RabbitTemplate rabbit, String exchange, String route, Duration timeout) {
        this.rabbit = rabbit;
        this.exchange = exchange;
        this.route = route;
        this.timeout = timeout;
        this.rabbit.setMandatory(true);
    }

    public Result publish(long outboxId, OriginalIngestedMessage original) {
        return send(exchange, route, outboxId, original);
    }

    public Result publishTrack(long outboxId, OriginalIngestedMessage original) {
        return send(OriginalIngestedMessage.EXCHANGE, TrackIngestRoute.ROUTING_KEY, outboxId, original);
    }

    private Result send(String exchange, String route, long outboxId, OriginalIngestedMessage original) {
        try {
            var properties = new MessageProperties();
            properties.setMessageId("ingest:" + outboxId);
            properties.setType(OriginalIngestedMessage.TYPE);
            properties.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
            properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
            var event = new Message(json.writeValueAsBytes(original), properties);
            // Correlation is per send, while the wire message ID is stable across attempts.
            var correlation = new CorrelationData();
            rabbit.send(exchange, route, event, correlation);
            var confirm = correlation.getFuture().get(timeout.toMillis(), TimeUnit.MILLISECONDS);
            if (correlation.getReturned() != null) return Result.UNROUTABLE;
            return confirm.isAck() ? Result.CONFIRMED : Result.NACKED;
        } catch (TimeoutException failure) {
            return Result.TIMEOUT;
        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
            return Result.TRANSPORT_FAILURE;
        } catch (ExecutionException | AmqpException failure) {
            return Result.TRANSPORT_FAILURE;
        } catch (JsonProcessingException failure) {
            return Result.INVALID_MESSAGE;
        }
    }
}
