package cn.iocoder.yudao.server;

import cn.iocoder.yudao.framework.tenant.core.util.TenantUtils;
import cn.iocoder.yudao.module.sanitation.event.api.ingest.IngestEventApi;
import cn.iocoder.yudao.module.sanitation.event.api.message.OriginalIngestedMessage;
import cn.iocoder.yudao.module.sanitation.event.config.IngestRabbitMQConfiguration;
import cn.iocoder.yudao.module.sanitation.event.config.IngestRelayProperties;
import cn.iocoder.yudao.module.sanitation.event.dal.mysql.ingest.IngestOutboxMapper;
import cn.iocoder.yudao.module.sanitation.event.service.ingest.IngestResult;
import cn.iocoder.yudao.module.sanitation.event.service.ingress.MobaTestIngressService;
import cn.iocoder.yudao.module.sanitation.event.service.relay.IngestOutboxPublisher;
import cn.iocoder.yudao.module.sanitation.event.service.relay.IngestOutboxRelay;
import cn.iocoder.yudao.module.sanitation.operation.mq.OriginalIngestedConsumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.amqp.RabbitAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static cn.iocoder.yudao.server.SanitationWeighingIntegrationTest.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes=SanitationRelayIntegrationTest.Fixture.class,
        properties={"spring.config.location=classpath:application-sanitation-test.yaml,classpath:application-eng002g13-test.yaml",
                    "yudao.sanitation.ingest-relay.enabled=true"},
        webEnvironment=SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("eng002g13-test")
@EnabledIfEnvironmentVariable(named="ENG002G13_DATABASE_TEST",matches="enabled")
class SanitationRelayIntegrationTest {
    @Autowired MobaTestIngressService ingress;
    @Autowired ConnectionFactory factory;
    @Autowired IngestOutboxMapper mapper;
    @Autowired IngestEventApi events;
    @Autowired PlatformTransactionManager transaction;

    @DynamicPropertySource
    static void broker(DynamicPropertyRegistry registry) {
        registry.add("spring.rabbitmq.host", () -> "127.0.0.1");
        registry.add("spring.rabbitmq.port", () -> System.getenv("ENG002G13_RABBIT_PORT"));
        registry.add("spring.rabbitmq.username", () -> "eng013_lab");
        registry.add("spring.rabbitmq.password", () -> System.getenv("ENG002G13_RABBIT_PASSWORD"));
        registry.add("spring.rabbitmq.publisher-confirm-type", () -> "correlated");
        registry.add("spring.rabbitmq.publisher-returns", () -> true);
    }

    @Test
    void brokerReturnsConfirmedMessagesAndRetriesLostConfirmWithoutRepeatingBusiness() throws Exception {
        var firstBytes = original("sample-a.raw");
        var secondBytes = original("sample-b.raw");
        assertAccepted(ingress.receive(bearer("ENG002G13_TOKEN_A"), firstBytes));
        assertAccepted(ingress.receive(bearer("ENG002G13_TOKEN_B"), secondBytes));
        var first = findOriginal(13201, firstBytes);
        var second = findOriginal(13202, secondBytes);
        long oldId;
        byte[] stale = "expired-claim-fixture".getBytes(StandardCharsets.US_ASCII);
        var runtime = source("lab_run","ENG002G13_RUNTIME_PASSWORD");
        try (var c = runtime.getConnection(); var q = c.prepareStatement(
                "UPDATE sanitation_ingest_outbox SET status='CLAIMED',attempt_count=1,"
                        + "claim_token=?,claim_until=UTC_TIMESTAMP(3)-INTERVAL 1 SECOND WHERE event_id=? AND tenant_id=1301")) {
            q.setBytes(1, stale); q.setLong(2, first.sourceEventId()); assertEquals(1,q.executeUpdate());
            try (var b = c.prepareStatement("UPDATE sanitation_ingest_outbox SET status='PENDING',attempt_count=0,"
                    + "next_retry_at=NULL,claim_until=NULL,claim_token=NULL WHERE event_id=? AND tenant_id=1301")) {
                b.setLong(1,second.sourceEventId());
                assertEquals(1,b.executeUpdate());
            }
            try (var find = c.prepareStatement("SELECT id FROM sanitation_ingest_outbox WHERE event_id=? AND tenant_id=1301")) {
                find.setLong(1, first.sourceEventId());
                try (var row = find.executeQuery()) { assertTrue(row.next()); oldId=row.getLong(1); }
            }
        }
        RabbitTemplate rabbit = new RabbitTemplate(factory);
        rabbit.execute(channel -> {
            channel.queueDeclare(OriginalIngestedMessage.QUEUE,true,false,false,Map.of(
                    "x-queue-type","quorum","x-dead-letter-exchange",OriginalIngestedMessage.DEAD_EXCHANGE,
                    "x-dead-letter-routing-key",OriginalIngestedMessage.ROUTING_KEY));
            return null;
        });
        var wrongRoute = new IngestOutboxPublisher(rabbit,OriginalIngestedMessage.EXCHANGE,"unroutable.fixture",Duration.ofSeconds(3));
        assertEquals(IngestOutboxPublisher.Result.UNROUTABLE, wrongRoute.publish(1, first));

        var lost = new AtomicBoolean();
        var clock = new FixtureClock();
        var publisher = new IngestOutboxPublisher(rabbit, OriginalIngestedMessage.EXCHANGE,
                OriginalIngestedMessage.ROUTING_KEY, Duration.ofSeconds(4)) {
            @Override
            public Result publish(long id, OriginalIngestedMessage message) {
                assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
                if (id == oldId && lost.compareAndSet(false,true)) {
                    assertEquals(0, TenantUtils.execute(1301L, () -> mapper.finish(1301, id, stale,
                            LocalDateTime.now(ZoneOffset.UTC), "PUBLISHED", null, LocalDateTime.now(ZoneOffset.UTC), null)));
                    assertEquals(Result.CONFIRMED, super.publish(id,message));
                    return Result.TIMEOUT; // Actual broker send, simulated loss of the publisher response.
                }
                return super.publish(id,message);
            }
        };
        var props = new IngestRelayProperties(true,List.of(1301L),1,Duration.ofSeconds(4),
                Duration.ofSeconds(40),Duration.ofSeconds(3),10);
        var relay = new IngestOutboxRelay(transaction,mapper,events,publisher,props,clock);
        var workers = Executors.newFixedThreadPool(2);
        try {
            var a = workers.submit(() -> relay.runOnce(1301));
            var b = workers.submit(() -> relay.runOnce(1301));
            assertEquals(1,a.get(15,TimeUnit.SECONDS));
            assertEquals(1,b.get(15,TimeUnit.SECONDS));
        } finally { workers.shutdownNow(); }
        assertTrue(lost.get());
        assertEquals("RETRY",outboxStatus(first));
        assertEquals("PUBLISHED",outboxStatus(second));
        clock.current=clock.current.plusSeconds(5);
        assertEquals(1,relay.runOnce(1301));
        assertEquals("PUBLISHED",outboxStatus(first));

        // Both refusals traverse the real listener and broker dead-letter binding.
        var invalid = new MessageProperties();
        invalid.setType(OriginalIngestedMessage.TYPE);
        invalid.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        rabbit.send(OriginalIngestedMessage.EXCHANGE,OriginalIngestedMessage.ROUTING_KEY,
                new Message("{}".getBytes(StandardCharsets.UTF_8),invalid));
        assertEquals(IngestOutboxPublisher.Result.CONFIRMED, publisher.publish(20000,
                new OriginalIngestedMessage(1302,first.sourceEventId(),first.originalSha256())));
        for (int n=0;n<2;n++) {
            var dead = rabbit.receive(OriginalIngestedMessage.DEAD_QUEUE,5000);
            assertNotNull(dead,"Missing refused delivery from quorum dead-letter queue");
            assertEquals(MessageDeliveryMode.PERSISTENT,dead.getMessageProperties().getReceivedDeliveryMode());
        }
        try (var c=setup().getConnection(); var q=c.prepareStatement(
                "SELECT COUNT(*) FROM sanitation_weighing_record WHERE tenant_id=1301 AND source_event_id IN (?,?)")) {
            q.setLong(1,first.sourceEventId());q.setLong(2,second.sourceEventId());
            try (var row=q.executeQuery()) { assertTrue(row.next()); assertEquals(2,row.getLong(1)); }
        }
    }

    private static String outboxStatus(OriginalIngestedMessage item) throws Exception {
        try (var c=setup().getConnection(); var q=c.prepareStatement(
                "SELECT status FROM sanitation_ingest_outbox WHERE tenant_id=1301 AND event_id=?")) {
            q.setLong(1,item.sourceEventId());
            try (var r=q.executeQuery()) {assertTrue(r.next());return r.getString(1);}
        }
    }

    private static void assertAccepted(IngestResult r) {
        assertTrue(r==IngestResult.COMMITTED || r==IngestResult.DUPLICATE_COMMITTED,r::name);
    }

    private static final class FixtureClock extends Clock {
        private volatile Instant current=Instant.now();
        @Override public ZoneId getZone() {return ZoneOffset.UTC;}
        @Override public Clock withZone(ZoneId zone) {return this;}
        @Override public Instant instant() {return current;}
    }

    @Configuration(proxyBeanMethods=false)
    @Import({SanitationWeighingIntegrationTest.Fixture.class, IngestRabbitMQConfiguration.class, OriginalIngestedConsumer.class})
    @ImportAutoConfiguration(RabbitAutoConfiguration.class)
    static class Fixture {}
}
