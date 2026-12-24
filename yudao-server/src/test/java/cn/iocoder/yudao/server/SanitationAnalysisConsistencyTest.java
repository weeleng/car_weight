package cn.iocoder.yudao.server;

import cn.iocoder.yudao.module.sanitation.analysis.controller.admin.vo.AnalysisVO;
import cn.iocoder.yudao.module.sanitation.analysis.service.AnalysisService;
import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.billing.api.AnalysisBillingApiImpl;
import cn.iocoder.yudao.module.sanitation.operation.api.AnalysisOperationApi;
import cn.iocoder.yudao.module.sanitation.operation.api.AnalysisOperationApiImpl;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.statistics.AnalysisOperationMapper;
import cn.iocoder.yudao.module.sanitation.operation.service.statistics.CollectionStatisticsService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static cn.iocoder.yudao.server.SanitationAnalysisIntegrationTest.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

@EnabledIfEnvironmentVariable(named = "ENG002G21_HTTP_TEST", matches = "enabled")
class SanitationAnalysisConsistencyTest {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final List<String> PROTECTED_TABLES = List.of(
            "sanitation_weighing_record", "sanitation_weighing_detail", "sanitation_weighing_review",
            "sanitation_weighing_review_detail", "sanitation_collection_task", "sanitation_collection_task_point",
            "sanitation_collection_task_weighing", "sanitation_transport_batch",
            "sanitation_transport_batch_weighing", "sanitation_delivery_record", "sanitation_delivery_revision",
            "sanitation_billing_contract", "sanitation_billing_rule", "sanitation_billing_run",
            "sanitation_billing_bill", "sanitation_billing_line", "sanitation_billing_basis");

    @Test
    void transactionAnnotationsRequireSingleReadOnlyRepeatableReadAndMandatoryDomainCalls() throws Exception {
        Transactional monthly = AnalysisService.class
                .getMethod("monthly", AnalysisVO.Query.class).getAnnotation(Transactional.class);
        Transactional export = AnalysisService.class
                .getMethod("export", AnalysisVO.Query.class).getAnnotation(Transactional.class);
        assertNotNull(monthly);
        assertNotNull(export);
        assertTrue(monthly.readOnly());
        assertTrue(export.readOnly());
        assertEquals(Isolation.REPEATABLE_READ, monthly.isolation());
        assertEquals(Isolation.REPEATABLE_READ, export.isolation());

        Transactional operation = AnalysisOperationApiImpl.class.getAnnotation(Transactional.class);
        Transactional billing = AnalysisBillingApiImpl.class.getAnnotation(Transactional.class);
        assertNotNull(operation);
        assertNotNull(billing);
        assertEquals(Propagation.MANDATORY, operation.propagation());
        assertEquals(Propagation.MANDATORY, billing.propagation());
        assertTrue(operation.readOnly());
        assertTrue(billing.readOnly());
    }

    @Test
    void domainApiProxyRefusesCallsOutsideATransaction() {
        var target = new AnalysisOperationApiImpl(mock(ProjectAccessApi.class), mock(SecurityFrameworkService.class),
                mock(CollectionStatisticsService.class), mock(AnalysisOperationMapper.class));
        var manager = new AbstractPlatformTransactionManager() {
            @Override protected Object doGetTransaction() { return new Object(); }
            @Override protected void doBegin(Object transaction, TransactionDefinition definition) {}
            @Override protected void doCommit(DefaultTransactionStatus status) {}
            @Override protected void doRollback(DefaultTransactionStatus status) {}
        };
        manager.setTransactionSynchronization(AbstractPlatformTransactionManager.SYNCHRONIZATION_NEVER);
        var factory = new ProxyFactory(target);
        factory.setInterfaces(AnalysisOperationApi.class);
        factory.addAdvice(new TransactionInterceptor(manager, new AnnotationTransactionAttributeSource()));
        var proxy = (AnalysisOperationApi) factory.getProxy();
        assertThrows(IllegalTransactionStateException.class, () -> proxy.weighing(13201L,
                java.time.Instant.parse("2026-11-01T00:00:00Z"),
                java.time.Instant.parse("2026-11-30T00:00:00Z"), false));
    }

    @Test
    void repeatedQueriesAreStableAndProtectedFactsRemainByteStable() throws Exception {
        assumeDatabase();
        String token = login(13401, 1301);
        Map<String, String> before = protectedSnapshot();

        JsonNode first = data(monthly(token, 1301, "13201", "2026-11", "WEIGHING,TASK,DELIVERY,BILLING"));
        JsonNode second = data(monthly(token, 1301, "13201", "2026-11", "WEIGHING,TASK,DELIVERY,BILLING"));
        var firstCopy = (com.fasterxml.jackson.databind.node.ObjectNode) first.deepCopy();
        var secondCopy = (com.fasterxml.jackson.databind.node.ObjectNode) second.deepCopy();
        firstCopy.remove("queriedAt");
        secondCopy.remove("queriedAt");
        assertEquals(firstCopy, secondCopy);

        var export = bytes("/sanitation/analysis/export?projectId=13201&month=2026-11&sections=WEIGHING,TASK,DELIVERY,BILLING",
                1301, token);
        assertEquals(200, export.statusCode());
        assertEquals("PK", new String(export.body(), 0, 2, StandardCharsets.US_ASCII));
        assertEquals(before, protectedSnapshot());
    }

    @Test
    void controlledConcurrentUpdatesNeverMixTaskAndBillingSnapshotsAndFailuresWriteNoFileBytes() throws Exception {
        assumeDatabase();
        String token = login(13401, 1301);
        long taskId;
        long billId;
        try (Connection connection = database(); Statement statement = connection.createStatement()) {
            try (ResultSet row = statement.executeQuery("SELECT id FROM sanitation_collection_task "
                    + "WHERE tenant_id=1301 AND project_id=13204 AND deleted=0 ORDER BY id LIMIT 1")) {
                assertTrue(row.next(), "Missing controlled consistency fixture task");
                taskId = row.getLong(1);
            }
            try (ResultSet row = statement.executeQuery("SELECT id FROM sanitation_billing_bill "
                    + "WHERE tenant_id=1301 AND project_id=13204 AND deleted=0 ORDER BY id LIMIT 1")) {
                assertTrue(row.next(), "Missing controlled consistency fixture bill");
                billId = row.getLong(1);
            }
        }
        try {
            setControlledState(taskId, billId, 0, new BigDecimal("10.00"));
            assertPair(token, "0", "10.00");

            try (Connection writer = database()) {
                writer.setAutoCommit(false);
                updateState(writer, taskId, billId, 2, new BigDecimal("20.00"));
                ExecutorService executor = Executors.newSingleThreadExecutor();
                try {
                    Future<JsonNode> duringUncommitted = executor.submit(
                            () -> data(monthly(token, 1301, "13204", "2026-06", "TASK,BILLING")));
                    assertPair(duringUncommitted.get(20, TimeUnit.SECONDS), "0", "10.00");
                } finally {
                    executor.shutdownNow();
                }
                writer.rollback();
            }
            assertPair(token, "0", "10.00");

            setControlledState(taskId, billId, 2, new BigDecimal("20.00"));
            assertPair(token, "1", "20.00");

            AtomicBoolean running = new AtomicBoolean(true);
            AtomicReference<Throwable> writerFailure = new AtomicReference<>();
            ExecutorService writerExecutor = Executors.newSingleThreadExecutor();
            Future<?> writer = writerExecutor.submit(() -> {
                boolean high = false;
                try (Connection connection = database()) {
                    connection.setAutoCommit(false);
                    while (running.get()) {
                        high = !high;
                        updateState(connection, taskId, billId, high ? 2 : 0, high ? new BigDecimal("20.00") : new BigDecimal("10.00"));
                        connection.commit();
                        Thread.sleep(5);
                    }
                } catch (Throwable failure) {
                    writerFailure.set(failure);
                }
            });
            Set<String> observed = new LinkedHashSet<>();
            try {
                for (int i = 0; i < 40; i++) {
                    JsonNode result = data(monthly(token, 1301, "13204", "2026-06", "TASK,BILLING"));
                    String completed = result.path("task").path("overview").path("completedCount").asText();
                    String receivable = result.path("billing").path("confirmedReceivableAmount").asText();
                    String pair = completed + "|" + receivable;
                    observed.add(pair);
                    assertTrue(pair.equals("0|10.00") || pair.equals("1|20.00"), "Mixed snapshot: " + pair);
                }
            } finally {
                running.set(false);
                writer.get(20, TimeUnit.SECONDS);
                writerExecutor.shutdownNow();
            }
            if (writerFailure.get() != null) throw new AssertionError(writerFailure.get());
            assertFalse(observed.isEmpty());

            var badExport = bytes("/sanitation/analysis/export?projectId=13201&month=2027-01&sections=WEIGHING",
                    1301, token);
            assertEquals(200, badExport.statusCode());
            assertFalse(badExport.body().length >= 2
                    && badExport.body()[0] == 'P' && badExport.body()[1] == 'K', "Failed export wrote XLSX bytes");
            JsonNode failure = JSON.readTree(badExport.body());
            assertNotEquals(0, failure.path("code").asInt());
            assertTrue(failure.path("data").isNull() || failure.path("data").isMissingNode());
        } finally {
            setControlledState(taskId, billId, 0, new BigDecimal("10.00"));
        }
    }

    private static void assumeDatabase() {
        Assumptions.assumeTrue(System.getenv("ENG002G21_DB_URL") != null, "Isolated database env required");
        Assumptions.assumeTrue(System.getenv("ENG002G21_DB_USER") != null, "Isolated database user required");
        Assumptions.assumeTrue(System.getenv("ENG002G21_DB_PASSWORD") != null, "Isolated database password required");
    }

    private static Connection database() throws Exception {
        return DriverManager.getConnection(System.getenv("ENG002G21_DB_URL"),
                System.getenv("ENG002G21_DB_USER"), System.getenv("ENG002G21_DB_PASSWORD"));
    }

    private static void setControlledState(long taskId, long billId, int status, BigDecimal amount) throws Exception {
        try (Connection connection = database()) {
            connection.setAutoCommit(false);
            updateState(connection, taskId, billId, status, amount);
            connection.commit();
        }
    }

    private static void updateState(Connection connection, long taskId, long billId, int status, BigDecimal amount) throws Exception {
        try (var task = connection.prepareStatement("UPDATE sanitation_collection_task SET status=?, update_time=update_time "
                + "WHERE id=? AND tenant_id=1301 AND project_id=13204 AND deleted=0");
             var bill = connection.prepareStatement("UPDATE sanitation_billing_bill SET amount=?, update_time=update_time "
                     + "WHERE id=? AND tenant_id=1301 AND project_id=13204 AND deleted=0")) {
            task.setInt(1, status);
            task.setLong(2, taskId);
            assertEquals(1, task.executeUpdate());
            bill.setBigDecimal(1, amount);
            bill.setLong(2, billId);
            assertEquals(1, bill.executeUpdate());
        }
    }

    private static void assertPair(String token, String completed, String amount) throws Exception {
        assertPair(data(monthly(token, 1301, "13204", "2026-06", "TASK,BILLING")), completed, amount);
    }

    private static void assertPair(JsonNode result, String completed, String amount) {
        assertEquals(completed, result.path("task").path("overview").path("completedCount").asText());
        assertEquals(amount, result.path("billing").path("confirmedReceivableAmount").asText());
    }

    private static Map<String, String> protectedSnapshot() throws Exception {
        Map<String, String> result = new LinkedHashMap<>();
        try (Connection connection = database()) {
            for (String table : PROTECTED_TABLES) result.put(table, tableDigest(connection, table));
        }
        return result;
    }

    private static String tableDigest(Connection connection, String table) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        long count = 0;
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT * FROM " + table + " ORDER BY 1")) {
            ResultSetMetaData metadata = rows.getMetaData();
            while (rows.next()) {
                count++;
                for (int i = 1; i <= metadata.getColumnCount(); i++) {
                    Object value = rows.getObject(i);
                    String rendered = value instanceof byte[] bytes ? HexFormat.of().formatHex(bytes) : String.valueOf(value);
                    digest.update(rendered.getBytes(StandardCharsets.UTF_8));
                    digest.update((byte) 0x1f);
                }
                digest.update((byte) '\n');
            }
        }
        return count + ":" + HexFormat.of().formatHex(digest.digest());
    }
}
