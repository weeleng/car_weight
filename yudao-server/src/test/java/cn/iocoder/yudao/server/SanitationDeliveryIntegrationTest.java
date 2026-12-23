package cn.iocoder.yudao.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.zip.ZipFile;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="ENG002G18_HTTP_TEST",matches="enabled")
class SanitationDeliveryIntegrationTest {
    static final ObjectMapper JSON=new ObjectMapper();
    static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    static final String DELIVERY="/sanitation/delivery";
    static final byte[] PDF="%PDF-1.4 G18 isolated receipt".getBytes(StandardCharsets.US_ASCII);

    record Session(long tenant,String token) {
        JsonNode get(String path) throws Exception { return json(path,null,tenant,token); }
        JsonNode post(String path,Object body) throws Exception { return json(path,body,tenant,token); }
        HttpResponse<byte[]> binary(String path) throws Exception {
            return HTTP.send(request(path,tenant,token).GET().build(),HttpResponse.BodyHandlers.ofByteArray());
        }
    }

    static HttpRequest.Builder request(String path,long tenant,String token) {
        int port=Integer.parseInt(Objects.requireNonNull(System.getenv("ENG002G18_HTTP_PORT")));
        assertTrue(port>1024&&port<=65535);
        var req=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/admin-api"+path))
                .timeout(Duration.ofSeconds(20)).header("tenant-id",Long.toString(tenant));
        if (token!=null) req.header("Authorization","Bearer "+token);
        return req;
    }

    static JsonNode json(String path,Object body,long tenant,String token) throws Exception {
        var req=request(path,tenant,token);
        if (body==null) req.GET();
        else req.header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
        var res=HTTP.send(req.build(),HttpResponse.BodyHandlers.ofString());
        assertEquals(200,res.statusCode(),path);
        return JSON.readTree(res.body());
    }

    static Session login(int user,long tenant) throws Exception {
        var auth=ok(json("/system/auth/login",Map.of("username","eng13lab"+user,"password",
                Objects.requireNonNull(System.getenv("ENG002G18_USER_"+user))),tenant,null));
        return new Session(tenant,auth.get("accessToken").asText());
    }

    static JsonNode ok(JsonNode result) {
        assertEquals(0,result.path("code").asInt(-1),()->result.path("msg").asText());
        return result.get("data");
    }

    static void denied(JsonNode result) {
        assertNotEquals(0,result.path("code").asInt(-1));
        assertTrue(result.path("data").isMissingNode()||result.path("data").isNull());
    }

    static Map<String,Object> meta(JsonNode previous) {
        var value=new HashMap<String,Object>();
        value.put("projectId",13201L); value.put("requestId",UUID.randomUUID().toString()); value.put("reason","隔离交付验证");
        if (previous!=null) {
            value.put("id",previous.get("id").asText()); value.put("expectedVersion",previous.get("version").asInt());
        }
        return value;
    }

    static String facility(Session actor) throws Exception {
        return ok(actor.post("/sanitation/facility/create",Map.of("projectId",13201L,
                "code","G18_"+UUID.randomUUID().toString().replace("-","").toUpperCase(Locale.ROOT),
                "name","隔离接收设施","type",0,"operator","隔离运营单位","mask",1,"address","隔离地址","status",0))).asText();
    }

    static OffsetDateTime fixedTime() {
        return OffsetDateTime.parse(Objects.requireNonNull(System.getenv("ENG002G18_FIXTURE_TIME")));
    }

    static Map<String,Object> batch(String facility,long vehicle,OffsetDateTime from) {
        return Map.of("command",meta(null),"facilityId",facility,"vehicleId",vehicle,
                "windowStart",from.toString(),"windowEnd",from.plusMinutes(20).toString(),
                "departedAt",from.plusMinutes(30).toString());
    }

    static Map<String,Object> record(JsonNode batch,JsonNode delivery,Object facts) {
        var input=new HashMap<String,Object>();
        input.put("command",meta(delivery));
        input.put("batchId",batch.path("id").asText());
        input.put("batchVersion",delivery==null?batch.path("version").asInt():delivery.path("batchVersion").asInt());
        if (facts!=null) input.put("facts",facts);
        return input;
    }

    static JsonNode upload(Session actor,JsonNode batch,JsonNode delivery,String name,String type,byte[] content) throws Exception {
        var boundary="g18-"+UUID.randomUUID();
        var input=new HashMap<>(meta(delivery));
        input.put("batchId",batch.path("id").asText());
        input.put("batchVersion",delivery.path("batchVersion").asInt());
        var body=new ByteArrayOutputStream();
        for (var e:input.entrySet()) body.write(("--"+boundary+"\r\nContent-Disposition: form-data; name=\""+e.getKey()
                +"\"\r\n\r\n"+e.getValue()+"\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(("--"+boundary+"\r\nContent-Disposition: form-data; name=\"file\"; filename=\""+name
                +"\"\r\nContent-Type: "+type+"\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(content);
        body.write(("\r\n--"+boundary+"--\r\n").getBytes(StandardCharsets.UTF_8));
        var res=HTTP.send(request(DELIVERY+"/attachment/upload",actor.tenant(),actor.token())
                .header("Content-Type","multipart/form-data; boundary="+boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray())).build(),HttpResponse.BodyHandlers.ofString());
        assertEquals(200,res.statusCode());
        return JSON.readTree(res.body());
    }

    static Map<String,Object> facts(int mode,String at,List<String> attachments) {
        return new HashMap<>(Map.of("weightMode",mode,"sourceType",2,"businessTime",at,"attachmentIds",attachments));
    }

    @Test
    void linksUploadsConfirmsReconcilesCorrectsAndVoidsThroughRealHttp() throws Exception {
        var admin=login(13401,1301);
        var facility=facility(admin);
        var start=fixedTime().minusMinutes(5);
        var draft=ok(admin.post(DELIVERY+"/batch/create",batch(facility,13301,start)));
        var weighing=Objects.requireNonNull(System.getenv("ENG002G18_FIXTURE_WEIGHING"));
        assertTrue(ok(admin.get(DELIVERY+"/batch/candidates?id="+draft.path("id").asText()
                +"&dateFrom="+start.toLocalDate()+"&dateTo="+start.plusDays(1).toLocalDate())).path("total").asLong()>0);
        var linked=ok(admin.post(DELIVERY+"/batch/link",Map.of("command",meta(draft),"weighingIds",List.of(weighing))));
        var transit=ok(admin.post(DELIVERY+"/batch/dispatch",meta(linked)));
        var created=ok(admin.post(DELIVERY+"/record/create",record(transit,null,null)));
        denied(upload(admin,transit,created,"test.html.pdf","application/pdf",PDF));
        var uploaded=ok(upload(admin,transit,created,"receipt.pdf","application/pdf",PDF));
        var file=uploaded.path("attachmentId").asText();
        var received=admin.binary(DELIVERY+"/attachment/download?id="+file);
        assertArrayEquals(PDF,received.body());
        assertEquals("nosniff",received.headers().firstValue("X-Content-Type-Options").orElseThrow());
        var attachments=ok(admin.get(DELIVERY+"/attachment/page?deliveryId="+created.path("id").asText()));
        assertFalse(attachments.path("list").get(0).has("fileContent"));
        var same=ok(upload(admin,transit,uploaded,"receipt.pdf","application/pdf",PDF));
        assertEquals(file,same.path("attachmentId").asText());
        var at=OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MILLIS).minusSeconds(2).toString();
        var reject=ok(admin.post(DELIVERY+"/record/reject",record(transit,same,facts(0,at,List.of(file)))));
        var accepted=facts(1,at,List.of(file));
        accepted.put("grossWeight","50.123"); accepted.put("tareWeight","20.123");
        accepted.put("ticketNumber","G18-"+weighing); accepted.put("ticketDate",at.substring(0,10));
        accepted.put("netWeight","30.001");
        denied(admin.post(DELIVERY+"/record/accept",record(transit,reject,accepted)));
        accepted.remove("netWeight");
        var acceptedInput=record(transit,reject,accepted);
        var done=ok(admin.post(DELIVERY+"/record/accept",acceptedInput));
        assertEquals(done,ok(admin.post(DELIVERY+"/record/accept",acceptedInput)));
        var detail=ok(admin.get(DELIVERY+"/ledger/detail?id="+transit.path("id").asText()));
        assertEquals("30.000",detail.path("latest").path("receivedNetWeight").asText());
        assertEquals("20.000",detail.path("preview").path("effectiveKg").asText());
        assertEquals("10.000",detail.path("preview").path("differenceKg").asText());
        var recheck=record(transit,done,null);
        recheck.put("expectedBasisSha256","0".repeat(64));
        denied(admin.post(DELIVERY+"/record/reconcile",recheck));
        recheck.put("expectedBasisSha256",detail.path("preview").path("digest").asText());
        recheck.put("reminderPct","20.000");
        var confirmed=ok(admin.post(DELIVERY+"/record/reconcile",recheck));
        assertTrue(ok(admin.get(DELIVERY+"/ledger/detail?id="+transit.path("id").asText()))
                .path("preview").path("exceedsReminder").asBoolean());
        var corrected=facts(2,at,List.of(file));
        corrected.put("netWeight","0.000"); corrected.put("ticketNumber","G18-"+weighing);
        corrected.put("ticketDate",at.substring(0,10));
        var zero=ok(admin.post(DELIVERY+"/record/correct",record(transit,confirmed,corrected)));
        var zeroDetail=ok(admin.get(DELIVERY+"/ledger/detail?id="+transit.path("id").asText()));
        assertEquals("0.000",zeroDetail.path("latest").path("receivedNetWeight").asText());
        assertEquals("30.000",zeroDetail.path("accepted").path("receivedNetWeight").asText());
        var from=LocalDate.now(ZoneId.of("Asia/Shanghai"));
        var excel=admin.binary(DELIVERY+"/ledger/export?dateFrom="+from.minusDays(1)+"&dateTo="+from);
        var workbook=Files.createTempFile("g18-delivery-", ".xlsx");
        try {
            Files.write(workbook,excel.body());
            try (var zip=new ZipFile(workbook.toFile())) {
                var sheet=zip.getEntry("xl/worksheets/sheet1.xml");
                assertNotNull(sheet);
                var sheetXml=new String(zip.getInputStream(sheet).readAllBytes(),StandardCharsets.UTF_8);
                var strings=zip.getEntry("xl/sharedStrings.xml");
                var stringXml=strings==null?"":new String(zip.getInputStream(strings).readAllBytes(),StandardCharsets.UTF_8);
                assertTrue((sheetXml+stringXml).contains("0.000"));
            }
        } finally {
            Files.deleteIfExists(workbook);
        }
        var updated=ok(admin.post("/sanitation/weighing/review/submit",Map.of(
                "weighingId",weighing,"expectedRevision",1,"decision","EXCLUDED",
                "requestId",UUID.randomUUID().toString(),"reason","隔离样本后续排除")));
        assertEquals(2,updated.path("revision").asInt());
        var shifted=ok(admin.get(DELIVERY+"/ledger/detail?id="+transit.path("id").asText()));
        assertTrue(shifted.path("preview").path("basisChanged").asBoolean());
        assertTrue(shifted.path("preview").path("effectiveKg").isNull());
        assertEquals("20.000",shifted.path("accepted").path("effectiveKg").asText());
        var stale=record(transit,zero,null);
        stale.put("expectedBasisSha256",zeroDetail.path("preview").path("digest").asText());
        denied(admin.post(DELIVERY+"/record/reconcile",stale));
        var quality=ok(admin.get("/sanitation/statistics/quality?projectId=13201&from="
                +start.toInstant()+"&to="+start.plusDays(1).toInstant()));
        assertNotNull(quality);
        var voided=ok(admin.post(DELIVERY+"/record/void",record(transit,zero,null)));
        var noWeigh=ok(admin.post(DELIVERY+"/record/accept",record(transit,voided,facts(0,at,List.of(file)))));
        var finalDetail=ok(admin.get(DELIVERY+"/record/get?id="+noWeigh.path("id").asText()));
        assertTrue(finalDetail.path("latest").path("receivedNetWeight").isNull());
        assertEquals("30.000",finalDetail.path("reconciled").path("receivedNetWeight").asText());
        assertArrayEquals(PDF,admin.binary(DELIVERY+"/attachment/download?id="+file).body());
    }
}
