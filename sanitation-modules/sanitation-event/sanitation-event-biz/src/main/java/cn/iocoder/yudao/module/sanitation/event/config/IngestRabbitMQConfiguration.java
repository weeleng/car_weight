package cn.iocoder.yudao.module.sanitation.event.config;

import cn.iocoder.yudao.module.sanitation.event.api.ingest.IngestEventApi;
import cn.iocoder.yudao.module.sanitation.event.api.message.OriginalIngestedMessage;
import cn.iocoder.yudao.module.sanitation.event.dal.mysql.ingest.IngestOutboxMapper;
import cn.iocoder.yudao.module.sanitation.event.job.IngestOutboxRelayJob;
import cn.iocoder.yudao.module.sanitation.event.service.relay.IngestOutboxPublisher;
import cn.iocoder.yudao.module.sanitation.event.service.relay.IngestOutboxRelay;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Clock;

@Configuration(proxyBeanMethods = false)
@Profile("(sanitation-test | eng002g13-test) & !prod & !production")
@ConditionalOnProperty(prefix="yudao.sanitation.ingest-relay", name="enabled", havingValue="true")
@EnableConfigurationProperties(IngestRelayProperties.class)
@EnableRabbit
public class IngestRabbitMQConfiguration {
    @Bean
    Declarables sanitationIngestTopology() {
        var exchange = new DirectExchange(OriginalIngestedMessage.EXCHANGE, true, false);
        var deadExchange = new DirectExchange(OriginalIngestedMessage.DEAD_EXCHANGE, true, false);
        var queue = QueueBuilder.durable(OriginalIngestedMessage.QUEUE).quorum()
                .deadLetterExchange(deadExchange.getName()).deadLetterRoutingKey(OriginalIngestedMessage.ROUTING_KEY)
                .build();
        var deadQueue = QueueBuilder.durable(OriginalIngestedMessage.DEAD_QUEUE).quorum().build();
        return new Declarables(exchange, deadExchange, queue, deadQueue,
                BindingBuilder.bind(queue).to(exchange).with(OriginalIngestedMessage.ROUTING_KEY),
                BindingBuilder.bind(deadQueue).to(deadExchange).with(OriginalIngestedMessage.ROUTING_KEY));
    }

    @Bean
    IngestOutboxPublisher ingestOutboxPublisher(ConnectionFactory factory, IngestRelayProperties properties) {
        if (!factory.isPublisherConfirms() || !factory.isPublisherReturns()) {
            throw new IllegalStateException("The isolated relay requires correlated confirms and returns");
        }
        return new IngestOutboxPublisher(new RabbitTemplate(factory), OriginalIngestedMessage.EXCHANGE,
                OriginalIngestedMessage.ROUTING_KEY, properties.confirmTimeout());
    }

    @Bean
    SimpleRabbitListenerContainerFactory sanitationIngressRabbitListenerContainerFactory(ConnectionFactory factory) {
        var listener = new SimpleRabbitListenerContainerFactory();
        listener.setConnectionFactory(factory);
        listener.setAcknowledgeMode(AcknowledgeMode.MANUAL);
        listener.setPrefetchCount(1);
        return listener;
    }

    @Bean
    IngestOutboxRelay ingestOutboxRelay(PlatformTransactionManager manager, IngestOutboxMapper mapper,
                                       IngestEventApi events, IngestOutboxPublisher publisher, IngestRelayProperties properties) {
        return new IngestOutboxRelay(manager, mapper, events, publisher, properties, Clock.systemUTC());
    }

    @Bean
    IngestOutboxRelayJob ingestOutboxRelayJob(IngestOutboxRelay relay, IngestRelayProperties properties) {
        return new IngestOutboxRelayJob(relay, properties);
    }
}
