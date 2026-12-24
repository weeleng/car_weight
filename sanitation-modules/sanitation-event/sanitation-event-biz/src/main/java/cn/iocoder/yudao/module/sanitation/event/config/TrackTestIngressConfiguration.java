package cn.iocoder.yudao.module.sanitation.event.config;

import cn.iocoder.yudao.module.sanitation.event.service.ingest.IngestService;
import cn.iocoder.yudao.module.sanitation.event.service.ingress.TrackTestEnvelopeParser;
import cn.iocoder.yudao.module.sanitation.event.service.ingress.TrackTestIngressService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration(proxyBeanMethods = false)
@Profile(TrackTestIngressProperties.PROFILE)
@ConditionalOnProperty(prefix = "yudao.sanitation.track-test", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(TrackTestIngressProperties.class)
public class TrackTestIngressConfiguration {
    @Bean
    TrackTestIngressService trackTestIngressService(TrackTestIngressProperties properties, IngestService ingress) {
        return new TrackTestIngressService(properties, new TrackTestEnvelopeParser(), ingress);
    }
}
