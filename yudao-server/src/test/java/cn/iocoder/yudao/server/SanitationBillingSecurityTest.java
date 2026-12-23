package cn.iocoder.yudao.server;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import static cn.iocoder.yudao.server.SanitationBillingIntegrationTest.*;

@EnabledIfEnvironmentVariable(named = "ENG002G19_HTTP_TEST", matches = "enabled")
class SanitationBillingSecurityTest {
    @Test
    void readOnlyRoleCannotExportAndAnotherTenantCannotReadProject() throws Exception {
        var reader = login(13402, 1301);
        data(request(BILLS, 1301, reader, null));
        denied(request(BILLS.replace("/bills", "/export"), 1301, reader, null));
        denied(request(BILLS, 1302, login(13406, 1302), null));
        denied(request(BILLS, 1301, null, null));
    }
}
