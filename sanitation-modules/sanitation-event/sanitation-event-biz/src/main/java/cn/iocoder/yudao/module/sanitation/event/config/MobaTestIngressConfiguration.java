package cn.iocoder.yudao.module.sanitation.event.config;

import cn.iocoder.yudao.module.sanitation.event.service.ingest.IngestService;
import cn.iocoder.yudao.module.sanitation.event.service.ingress.MobaEnvelopeParser;
import cn.iocoder.yudao.module.sanitation.event.service.ingress.MobaTestIngressService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration(proxyBeanMethods = false)
@Profile("(sanitation-test | eng002g13-test) & !prod & !production")
@ConditionalOnProperty(prefix = "yudao.sanitation.moba-test", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(MobaTestIngressProperties.class)
public class MobaTestIngressConfiguration {
    @Bean
    MobaTestIngressService mobaTestIngressService(MobaTestIngressProperties properties, IngestService ingress) {
        return new MobaTestIngressService(properties, new MobaEnvelopeParser(), ingress);
    }
}
