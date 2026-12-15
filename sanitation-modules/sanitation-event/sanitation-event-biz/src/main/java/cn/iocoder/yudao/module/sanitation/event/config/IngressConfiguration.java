package cn.iocoder.yudao.module.sanitation.event.config;

import cn.iocoder.yudao.module.sanitation.auth.core.IngressAuthorizer;
import cn.iocoder.yudao.module.sanitation.auth.core.TerminalAuthenticator;
import cn.iocoder.yudao.module.sanitation.common.http.ProtocolVersions;
import cn.iocoder.yudao.module.sanitation.device.api.ingress.TerminalIngressApi;
import cn.iocoder.yudao.module.sanitation.event.service.ingest.ConfiguredIngressVersionPolicy;
import cn.iocoder.yudao.module.sanitation.event.service.ingest.DatabaseAuthorizationVerifier;
import cn.iocoder.yudao.module.sanitation.event.service.ingest.DatabaseCredentialVerifier;
import cn.iocoder.yudao.module.sanitation.event.service.ingest.DatabaseSourceScopeVerifier;
import cn.iocoder.yudao.module.sanitation.http.codec.TerminalJsonCodec;
import cn.iocoder.yudao.module.sanitation.ingress.core.IngressLimits;
import cn.iocoder.yudao.module.sanitation.ingress.core.IngressOrchestrator;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import java.time.Clock;
import java.util.List;
import java.util.Set;

@Configuration(proxyBeanMethods = false)
public class IngressConfiguration {
    @Bean
    public IngressOrchestrator sanitationIngressOrchestrator(TerminalIngressApi terminals, Environment environment) {
        Clock clock = Clock.systemUTC();
        var allowed = Binder.get(environment).bind("yudao.sanitation.ingress.allowed-versions",
                Bindable.listOf(ProtocolVersions.class)).orElse(List.of());
        var limits = new IngressLimits(256, 1_400_000, 1_048_576, 1_500_000);
        var source = new DatabaseSourceScopeVerifier(terminals);
        return new IngressOrchestrator(new TerminalAuthenticator(new DatabaseCredentialVerifier(terminals, clock), clock),
                new TerminalJsonCodec(), new IngressAuthorizer(new DatabaseAuthorizationVerifier(terminals), clock),
                source, new ConfiguredIngressVersionPolicy(Set.copyOf(allowed)), limits, clock, source::resolve);
    }
}
