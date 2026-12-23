package cn.iocoder.yudao.server;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import java.time.LocalDate;
import java.util.Map;
import static cn.iocoder.yudao.server.SanitationDeliveryIntegrationTest.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="ENG002G18_HTTP_TEST",matches="enabled")
class SanitationDeliverySecurityTest {
    @Test
    void realSessionsEnforceProjectTenantAndStandaloneAttachmentPermission() throws Exception {
        var admin=login(13401,1301);
        var reader=login(13402,1301);
        var otherTenant=login(13406,1302);
        var noProject=login(13407,1301);
        var facility=facility(admin);
        var draft=ok(admin.post(DELIVERY+"/batch/create",batch(facility,13301,fixedTime().minusHours(4))));
        var batchId=draft.path("id").asText();
        var path=DELIVERY+"/batch/get?id="+batchId;
        assertEquals(batchId,ok(reader.get(path)).path("id").asText());
        denied(otherTenant.get(path));
        denied(noProject.get(path));
        denied(json(path,null,1301,null));
        denied(reader.post(DELIVERY+"/batch/dispatch",meta(draft)));
        String date=LocalDate.now().toString();
        var empty=ok(noProject.get(DELIVERY+"/batch/page?dateFrom="+date+"&dateTo="+date));
        assertEquals(0,empty.path("total").asLong());
        denied(reader.get(DELIVERY+"/batch/page?projectId=13202&dateFrom="+date+"&dateTo="+date));
        var transit=ok(admin.post(DELIVERY+"/batch/dispatch",meta(draft)));
        var delivery=ok(admin.post(DELIVERY+"/record/create",record(transit,null,null)));
        var upload=ok(upload(admin,transit,delivery,"receipt.pdf","application/pdf",PDF));
        String attachment=upload.path("attachmentId").asText();
        denied(reader.get(DELIVERY+"/attachment/page?deliveryId="+delivery.path("id").asText()));
        denied(otherTenant.get(DELIVERY+"/attachment/download?id="+attachment));
        denied(json(DELIVERY+"/attachment/download?id="+attachment,null,1301,null));
        denied(reader.get(DELIVERY+"/ledger/export?dateFrom="+date+"&dateTo="+date));
    }
}
