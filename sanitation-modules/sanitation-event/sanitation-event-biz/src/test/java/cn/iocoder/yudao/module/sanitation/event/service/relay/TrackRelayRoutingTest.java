package cn.iocoder.yudao.module.sanitation.event.service.relay;

import cn.iocoder.yudao.module.sanitation.event.api.message.OriginalIngestedMessage;
import cn.iocoder.yudao.module.sanitation.event.api.message.TrackIngestRoute;
import cn.iocoder.yudao.module.sanitation.event.config.TrackTestIngressConfiguration;
import cn.iocoder.yudao.module.sanitation.event.controller.ingress.TrackTestIngressController;
import cn.iocoder.yudao.module.sanitation.event.service.ingress.TrackTestIngressService;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TrackRelayRoutingTest {
    @Test
    void publisherKeepsOldRouteAndSendsTrackOnlyOnFixedRoute() {
        var observed = new java.util.ArrayList<String>();
        var template = new RabbitTemplate() {
            @Override
            public void send(String exchange, String route, Message message, CorrelationData correlation) {
                assertEquals(OriginalIngestedMessage.EXCHANGE, exchange);
                observed.add(route);
                assertEquals(OriginalIngestedMessage.TYPE, message.getMessageProperties().getType());
                assertEquals(MessageDeliveryMode.PERSISTENT, message.getMessageProperties().getDeliveryMode());
                correlation.getFuture().complete(new CorrelationData.Confirm(true, null));
            }
        };
        var publisher=new IngestOutboxPublisher(template,OriginalIngestedMessage.EXCHANGE,OriginalIngestedMessage.ROUTING_KEY,Duration.ofSeconds(1));
        var original=new OriginalIngestedMessage(1,2,"a".repeat(64));
        assertEquals(IngestOutboxPublisher.Result.CONFIRMED,publisher.publish(4,original));
        assertEquals(IngestOutboxPublisher.Result.CONFIRMED,publisher.publishTrack(4,original));
        assertEquals(List.of(OriginalIngestedMessage.ROUTING_KEY,TrackIngestRoute.ROUTING_KEY),observed);
        assertEquals(-1,TrackIngestRoute.sourceKind("track-test-board"));
        assertEquals(-1,TrackIngestRoute.sourceKind("MOBA-TEST"));
        assertEquals(2,TrackIngestRoute.sourceKind("TRACK-TEST-PDA"));
    }

    @Test
    void defaultAndProductionProfilesKeepTestEndpointDisabled() {
        for (String[] profiles : List.of(new String[]{"sanitation-test"},new String[]{"sanitation-test","prod"},
                new String[]{"sanitation-test","production"})) {
            try (var context=new AnnotationConfigApplicationContext()) {
                context.getEnvironment().setActiveProfiles(profiles);
                if (profiles.length>1) context.getEnvironment().getPropertySources().addFirst(
                        new MapPropertySource("trackflag",Map.of("yudao.sanitation.track-test.enabled","true")));
                context.register(TrackTestIngressConfiguration.class,TrackTestIngressController.class);
                context.refresh();
                assertEquals(0,context.getBeanNamesForType(TrackTestIngressController.class).length);
                assertEquals(0,context.getBeanNamesForType(TrackTestIngressService.class).length);
            }
        }
    }
}
