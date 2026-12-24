package cn.iocoder.yudao.module.sanitation.event.config;

import cn.iocoder.yudao.module.sanitation.event.api.message.OriginalIngestedMessage;
import cn.iocoder.yudao.module.sanitation.event.api.message.TrackIngestRoute;
import org.springframework.amqp.core.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.*;

@Configuration(proxyBeanMethods = false)
@Profile(TrackTestIngressProperties.PROFILE)
@ConditionalOnExpression("${yudao.sanitation.track-test.enabled:false} && ${yudao.sanitation.ingest-relay.enabled:false}")
public class TrackRabbitMQConfiguration {
    @Bean
    Declarables trackQueues() {
        var queue = QueueBuilder.durable(TrackIngestRoute.QUEUE).quorum()
                .deadLetterExchange(TrackIngestRoute.DEAD_EXCHANGE).deadLetterRoutingKey(TrackIngestRoute.ROUTING_KEY)
                .withArgument("x-overflow", "reject-publish")
                .withArgument("x-dead-letter-strategy", "at-least-once").build();
        var dead = QueueBuilder.durable(TrackIngestRoute.DEAD_QUEUE).quorum().build();
        var exchange = new DirectExchange(OriginalIngestedMessage.EXCHANGE, true, false);
        var failed = new DirectExchange(TrackIngestRoute.DEAD_EXCHANGE, true, false);
        return new Declarables(queue, dead, failed,
                BindingBuilder.bind(queue).to(exchange).with(TrackIngestRoute.ROUTING_KEY),
                BindingBuilder.bind(dead).to(failed).with(TrackIngestRoute.ROUTING_KEY));
    }
}
