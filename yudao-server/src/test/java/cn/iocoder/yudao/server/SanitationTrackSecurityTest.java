package cn.iocoder.yudao.server;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static cn.iocoder.yudao.server.SanitationTrackIntegrationTest.*;

@EnabledIfEnvironmentVariable(named = "ENG002G20_HTTP_TEST", matches = "enabled")
class SanitationTrackSecurityTest {
    @Test
    void liveEndpointDeniesAnotherTenantProjectAnonymousAndInvalidLimit() throws Exception {
        denied(request(LATEST, 1302, login(13406, 1302), null));
        denied(request(LATEST, 1301, null, null));
        denied(request(LATEST.replace("13201", "13202"), 1301, login(13402, 1301), null));
        denied(request(history() + "&limit=501", 1301, login(13401, 1301), null));
    }
}
