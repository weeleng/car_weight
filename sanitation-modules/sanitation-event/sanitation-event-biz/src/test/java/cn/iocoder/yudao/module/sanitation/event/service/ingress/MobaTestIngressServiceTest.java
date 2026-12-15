package cn.iocoder.yudao.module.sanitation.event.service.ingress;

import cn.iocoder.yudao.module.sanitation.event.config.MobaTestIngressProperties;
import cn.iocoder.yudao.module.sanitation.event.config.MobaTestIngressProperties.Binding;
import cn.iocoder.yudao.module.sanitation.event.service.ingest.IngestResult;
import org.junit.jupiter.api.Test;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class MobaTestIngressServiceTest {
    @Test
    void onlyTheEnabledMappedEnvelopeReachesExistingReliabilityService() throws Exception {
        var bindings = List.of(new Binding("LB3-966 001", "MOBA-TEST-T02", "MOBA-000002", 1301, 13202, 13302, "663"));
        var attempts = new AtomicInteger();
        var service = new MobaTestIngressService(new MobaTestIngressProperties(true, "MOBA-TEST", "0", bindings),
                new MobaEnvelopeParser(), input -> {
                    attempts.incrementAndGet();
                    return IngestResult.COMMITTED;
                });
        byte[] token = new byte[32];
        new SecureRandom().nextBytes(token);
        String bearer = "Bearer " + HexFormat.of().formatHex(token);
        var raw = MobaEnvelopeParserTest.sample("sample-b.raw", 516,
                "4cba112440095068ee182c970213f7f7fb6b7aad8c617a1c85013faacb05a725");
        assertEquals(IngestResult.REJECTED, service.receive("invalid", raw));
        assertEquals(IngestResult.COMMITTED, service.receive(bearer, raw));
        assertEquals(IngestResult.REJECTED, service.receive(bearer, new byte[]{0}));
        var disabled = new MobaTestIngressService(new MobaTestIngressProperties(false, null, null, List.of()),
                new MobaEnvelopeParser(), input -> fail("Disabled adapter cannot invoke persistence"));
        assertEquals(IngestResult.REJECTED, disabled.receive(bearer, raw));
        assertEquals(1, attempts.get());
    }
}
