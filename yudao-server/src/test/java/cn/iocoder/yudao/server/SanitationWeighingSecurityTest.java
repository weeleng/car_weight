package cn.iocoder.yudao.server;

import cn.iocoder.yudao.framework.common.biz.system.permission.PermissionCommonApi;
import cn.iocoder.yudao.framework.common.biz.system.permission.dto.DeptDataPermissionRespDTO;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkServiceImpl;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.sanitation.event.service.ingest.IngestResult;
import cn.iocoder.yudao.module.sanitation.event.service.ingress.MobaTestIngressService;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing.WeighingController;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.weighing.WeighingDetailDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.weighing.WeighingDetailMapper;
import cn.iocoder.yudao.module.sanitation.operation.service.security.WeighingProjectAccessService;
import cn.iocoder.yudao.module.sanitation.operation.service.weighing.WeighingProjectionService;
import cn.iocoder.yudao.module.sanitation.operation.service.weighing.WeighingQueryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.sql.Timestamp;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

import static cn.iocoder.yudao.server.SanitationWeighingIntegrationTest.bearer;
import static cn.iocoder.yudao.server.SanitationWeighingIntegrationTest.findOriginal;
import static cn.iocoder.yudao.server.SanitationWeighingIntegrationTest.original;
import static cn.iocoder.yudao.server.SanitationWeighingIntegrationTest.source;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = SanitationWeighingSecurityTest.Fixture.class,
        properties = "spring.config.location=classpath:application-sanitation-test.yaml,classpath:application-eng002g13-test.yaml",
        webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("eng002g13-test")
@EnabledIfEnvironmentVariable(named = "ENG002G13_DATABASE_TEST", matches = "enabled")
class SanitationWeighingSecurityTest {

    private static final String PATH = "/sanitation/weighing";
    @Autowired WeighingController controller;
    @Autowired MobaTestIngressService ingress;
    @Autowired WeighingProjectionService projection;
    @Autowired WeighingDetailMapper details;
    @Autowired PlatformTransactionManager transactions;

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
        TenantContextHolder.clear();
    }

    @Test
    void sevenAuthorizedFixtureIdentitiesAndAnonymousUseScopedSqlAndSeparateOriginalPermission() throws Exception {
        byte[] rawA = original("sample-a.raw");
        byte[] rawB = original("sample-b.raw");
        persist(rawA, "ENG002G13_TOKEN_A", 13201);
        persist(rawB, "ENG002G13_TOKEN_B", 13202);
        var mvc = MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(new Denials()).build();

        login(13401, 1301);
        assertSummary(mvc, 2, 60);
        mvc.perform(get(PATH + "/page").param("pageSize", "1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2)).andExpect(jsonPath("$.data.list.length()").value(1));
        long a = idFor(mvc, 13201);
        long b = idFor(mvc, 13202);
        assertOriginal(mvc, a, rawA, 13201);
        assertOriginal(mvc, b, rawB, 13202);
        mvc.perform(get(PATH + "/get").param("id", Long.toString(a))).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.record.projectId").value(13201))
                .andExpect(jsonPath("$.data.bins.length()").value(1));
        new TransactionTemplate(transactions).executeWithoutResult(transaction -> {
            transaction.setRollbackOnly();
            var extraBin = new WeighingDetailDO();
            extraBin.setTenantId(1301L);
            extraBin.setWeighingId(a);
            extraBin.setDetailNo(2);
            extraBin.setIdentificationStatus("UNKNOWN");
            extraBin.setAttributionStatus("UNKNOWN");
            assertEquals(1, details.insert(extraBin));
            try {
                mvc.perform(get(PATH + "/get").param("id", Long.toString(a))).andExpect(status().isOk())
                        .andExpect(jsonPath("$.data.bins.length()").value(2));
                assertSummary(mvc, 2, 60);
            } catch (Exception error) {
                throw new AssertionError(error);
            }
        });

        login(13402, 1301);
        assertSummary(mvc, 1, 60);
        mvc.perform(get(PATH + "/page").param("projectId", "13202")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));
        assertDenied(mvc, "/get", b, 404);
        assertDenied(mvc, "/original", b, 404);
        assertOriginal(mvc, a, rawA, 13201);

        login(13403, 1301);
        assertSummary(mvc, 1, 0);
        assertDenied(mvc, "/get", a, 404);
        assertOriginal(mvc, b, rawB, 13202);

        login(13404, 1301);
        assertSummary(mvc, 2, 60);
        assertDenied(mvc, "/original", a, 403);

        login(13405, 1301);
        mvc.perform(get(PATH + "/page")).andExpect(status().isForbidden()).andExpect(content().string(""));
        assertDenied(mvc, "/original", a, 403);

        login(13406, 1302);
        assertSummary(mvc, 0, 0);
        assertDenied(mvc, "/get", a, 404);
        assertDenied(mvc, "/original", b, 404);
        TenantContextHolder.setTenantId(1301L);
        assertSummary(mvc, 0, 0);

        login(13407, 1301);
        assertSummary(mvc, 0, 0);
        mvc.perform(get(PATH + "/page")).andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(0));
        assertDenied(mvc, "/get", a, 404);

        clearSecurity();
        mvc.perform(get(PATH + "/page")).andExpect(status().isForbidden()).andExpect(content().string(""));
        assertDenied(mvc, "/original", a, 403);
    }

    @Test
    void changesToRealSourceGrantAndUntrustedReportFieldsCannotAlterTrustedScope() throws Exception {
        var bytes = original("sample-a.raw");
        String auth = bearer("ENG002G13_TOKEN_A");
        persist(bytes, "ENG002G13_TOKEN_A", 13201);
        var originalId = findOriginal(13201, bytes).sourceEventId();
        var mapper = new ObjectMapper();
        var report = (ObjectNode) mapper.readTree(bytes);
        var event = (ObjectNode) report.path("Events").get(0);
        event.put("tenant_id", 1302).put("project_id", 13203).put("vehicle_id", 13302);
        assertEquals(IngestResult.REJECTED, ingress.receive(auth, mapper.writeValueAsBytes(report)));
        ((ObjectNode) event.path("WeighingInfo")).put("ScaleId", "UNCONFIGURED-SCALE");
        assertEquals(IngestResult.REJECTED, ingress.receive(auth, mapper.writeValueAsBytes(report)));
        try (var c = source("lab_run", "ENG002G13_RUNTIME_PASSWORD").getConnection()) {
            Timestamp expiry;
            try (var s = c.createStatement(); var r = s.executeQuery(
                    "SELECT expires_at,enabled FROM sanitation_source_grant WHERE id=13101 AND tenant_id=1301")) {
                assertTrue(r.next());
                assertTrue(r.getBoolean(2));
                expiry = r.getTimestamp(1);
            }
            try (var s = c.createStatement()) {
                try {
                    assertEquals(1, s.executeUpdate(
                            "UPDATE sanitation_source_grant SET enabled=0 WHERE id=13101 AND tenant_id=1301"));
                    assertEquals(IngestResult.REJECTED, ingress.receive(auth, bytes));
                    assertEquals(1, s.executeUpdate("UPDATE sanitation_source_grant"
                            + " SET enabled=1,expires_at=UTC_TIMESTAMP(3)-INTERVAL 1 DAY WHERE id=13101 AND tenant_id=1301"));
                    assertEquals(IngestResult.REJECTED, ingress.receive(auth, bytes));
                } finally {
                    try (var restore = c.prepareStatement("UPDATE sanitation_source_grant"
                            + " SET enabled=1,expires_at=? WHERE id=13101 AND tenant_id=1301")) {
                        restore.setTimestamp(1, expiry);
                        assertEquals(1, restore.executeUpdate());
                    }
                }
            }
            try (var q = c.prepareStatement(
                    "SELECT tenant_id,project_id,vehicle_id,raw_payload FROM sanitation_ingest_event WHERE id=?")) {
                q.setLong(1, originalId);
                try (var row = q.executeQuery()) {
                    assertTrue(row.next());
                    assertEquals(1301, row.getLong(1));
                    assertEquals(13201, row.getLong(2));
                    assertEquals(13301, row.getLong(3));
                    assertArrayEquals(bytes, row.getBytes(4));
                }
            }
        }
        assertEquals(IngestResult.DUPLICATE_COMMITTED, ingress.receive(auth, bytes));
    }

    private void persist(byte[] sample, String token, long project) throws Exception {
        var status = ingress.receive(bearer(token), sample);
        assertTrue(status == IngestResult.COMMITTED || status == IngestResult.DUPLICATE_COMMITTED, status::name);
        assertEquals(WeighingProjectionService.Outcome.ACKNOWLEDGE, projection.consume(findOriginal(project, sample)));
    }

    private static void login(long id, long tenant) {
        var principal = new LoginUser().setId(id).setTenantId(tenant);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));
        TenantContextHolder.setTenantId(tenant);
    }

    private static long idFor(MockMvc mvc, long project) throws Exception {
        var response = mvc.perform(get(PATH + "/page").param("projectId", Long.toString(project)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1))
                .andReturn().getResponse();
        return new ObjectMapper().readTree(response.getContentAsByteArray()).path("data").path("list").get(0).path("id").longValue();
    }

    private static void assertSummary(MockMvc mvc, int count, int net) throws Exception {
        mvc.perform(get(PATH + "/summary")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recordCount").value(count))
                .andExpect(jsonPath("$.data.reportedNetWeight").value(org.hamcrest.Matchers.is((double) net), Double.class))
                .andExpect(jsonPath("$.data.confirmedCount").value(0));
    }

    private static void assertOriginal(MockMvc mvc, long id, byte[] raw, long project) throws Exception {
        var original = findOriginal(project, raw);
        mvc.perform(get(PATH + "/original").param("id", Long.toString(id))).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sourceEventId").value(original.sourceEventId()))
                .andExpect(jsonPath("$.data.originalBase64").value(Base64.getEncoder().encodeToString(raw)))
                .andExpect(jsonPath("$.data.sha256").value(original.originalSha256()));
    }

    private static void assertDenied(MockMvc mvc, String endpoint, long id, int code) throws Exception {
        mvc.perform(get(PATH + endpoint).param("id", Long.toString(id)))
                .andExpect(status().is(code)).andExpect(content().string(""));
    }

    @RestControllerAdvice
    static class Denials {
        @ExceptionHandler(AccessDeniedException.class)
        ResponseEntity<Void> forbidden() { return ResponseEntity.status(403).build(); }

        @ExceptionHandler(ServiceException.class)
        ResponseEntity<Void> notFound(ServiceException failure) {
            return ResponseEntity.status(failure.getCode()).build();
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableMethodSecurity
    @Import({SanitationWeighingIntegrationTest.Fixture.class, WeighingController.class,
            WeighingQueryService.class, WeighingProjectAccessService.class})
    static class Fixture {
        @Bean("ss")
        SecurityFrameworkServiceImpl permissions() {
            return new SecurityFrameworkServiceImpl(new PermissionCommonApi() {
                @Override
                public boolean hasAnyPermissions(Long user, String... permissions) {
                    return Arrays.stream(permissions).anyMatch(permission -> switch (permission) {
                        case "sanitation:weighing:query" -> user >= 13401 && user <= 13407 && user != 13405;
                        case "sanitation:weighing:original" -> user >= 13401 && user <= 13407
                                && user != 13404 && user != 13405;
                        default -> false;
                    });
                }

                @Override
                public boolean hasAnyRoles(Long user, String... roles) { return false; }

                @Override
                public DeptDataPermissionRespDTO getDeptDataPermission(Long user) {
                    throw new UnsupportedOperationException("No department permission scope in this fixture");
                }
            });
        }
    }
}
