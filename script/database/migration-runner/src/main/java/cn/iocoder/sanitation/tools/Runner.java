package cn.iocoder.sanitation.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;

public final class Runner {
    private static final String LAB_HISTORY = "flyway_sanitation_schema_history";
    private static final String WEIGHING_MIGRATION = "V0003__sanitation_weighing.sql";
    private static final String BASE_MIGRATION = "V0004__sanitation_base.sql";
    private static final String REVIEW_MIGRATION = "V0005__sanitation_weighing_review.sql";
    private static final Set<String> REVIEW_TABLES = Set.of("sanitation_weighing_review", "sanitation_weighing_review_detail");
    private static final String COLLECTION_MIGRATION = "V0006__sanitation_collection_task.sql";
    private static final Set<String> COLLECTION_TABLES = Set.of("sanitation_collection_plan",
            "sanitation_collection_task", "sanitation_collection_task_point",
            "sanitation_collection_task_weighing", "sanitation_collection_task_log");
    private static final String DELIVERY_MIGRATION = "V0007__sanitation_delivery.sql";
    private static final Set<String> DELIVERY_TABLES = Set.of("sanitation_disposal_facility",
            "sanitation_transport_batch", "sanitation_transport_batch_weighing", "sanitation_delivery_record",
            "sanitation_delivery_revision", "sanitation_delivery_attachment", "sanitation_delivery_log");
    private static final String BILLING_MIGRATION = "V0008__sanitation_billing.sql";
    private static final Set<String> BILLING_TABLES = Set.of("sanitation_billing_contract", "sanitation_billing_rule",
            "sanitation_billing_run", "sanitation_billing_claim", "sanitation_billing_bill",
            "sanitation_billing_line", "sanitation_billing_basis", "sanitation_billing_command");
    private static final String TRACKLAB_MIGRATION = "V0009__sanitation_track.sql";
    private static final Set<String> TRACKLAB_TABLES = Set.of("sanitation_track_inbox", "sanitation_track_point",
            "sanitation_vehicle_latest_position");
    private static final String EXCEPTION_MIGRATION = "V0010__sanitation_operation_exception.sql";
    private static final Set<String> EXCEPTION_TABLES = Set.of("sanitation_operation_exception",
            "sanitation_operation_exception_log");
    private static final String SETTLEMENT_MIGRATION = "V0011__sanitation_billing_customer_settlement.sql";
    private static final Set<String> SETTLEMENT_TABLES = Set.of("sanitation_billing_customer_grant",
            "sanitation_billing_bill_settlement", "sanitation_billing_bill_settlement_log");
    private static final String ROUTE_SCHEDULE_MIGRATION = "V0012__sanitation_collection_route_schedule.sql";
    private static final Set<String> ROUTE_SCHEDULE_TABLES = Set.of("sanitation_collection_route",
            "sanitation_collection_route_version", "sanitation_collection_route_point",
            "sanitation_collection_schedule", "sanitation_collection_schedule_version",
            "sanitation_collection_generation");
    private static final String SPATIAL_MIGRATION = "V0013__sanitation_spatial_location.sql";
    private static final Set<String> SPATIAL_TABLES = Set.of("sanitation_producer_location_version",
            "sanitation_service_point_location_version");
    private static final String GEOFENCE_MIGRATION = "V0014__sanitation_geofence.sql";
    private static final Set<String> GEOFENCE_TABLES = Set.of("sanitation_geofence", "sanitation_geofence_version");
    private static final List<String> SCRIPTS = List.of(
            "V0001__sanitation_device.sql", "V0002__sanitation_ingest.sql", WEIGHING_MIGRATION, BASE_MIGRATION, REVIEW_MIGRATION,
            COLLECTION_MIGRATION, DELIVERY_MIGRATION, BILLING_MIGRATION, TRACKLAB_MIGRATION, EXCEPTION_MIGRATION,
            SETTLEMENT_MIGRATION, ROUTE_SCHEDULE_MIGRATION, SPATIAL_MIGRATION, GEOFENCE_MIGRATION);
    private static final Set<String> BASE_TABLES = Set.of("sanitation_project", "sanitation_project_user",
            "sanitation_producer", "sanitation_service_point", "sanitation_rfid_binding", "sanitation_vehicle",
            "sanitation_vehicle_history", "sanitation_device", "sanitation_device_installation");
    private static final Set<String> WEIGHING_TABLES = Set.of("sanitation_weighing_record",
            "sanitation_weighing_detail", "sanitation_business_inbox", "sanitation_business_outbox");
    private static final Set<String> DEVICE_TABLES = Set.of("sanitation_terminal", "sanitation_source_grant");
    private static final Set<String> INGEST_TABLES = Set.of("sanitation_ingest_event", "sanitation_ingest_outbox");
    private static final Pattern IDENTIFIER = Pattern.compile("[a-z][a-z0-9_]*");
    private static final Pattern TABLE = Pattern.compile("CREATE TABLE (sanitation_[a-z_]+) \\(\n(.*?)\n\\)", Pattern.DOTALL);
    private static final Pattern COLUMN = Pattern.compile("^ {4}([a-z_][a-z_0-9]*) ([a-z]+(?:\\([0-9,]+\\))?)(.*)$", Pattern.MULTILINE);
    private static final Pattern INDEX = Pattern.compile("^ {4}(?:(PRIMARY) KEY|(?:(UNIQUE) )?KEY ([a-z_0-9]+)) "
            + "\\(([a-z_0-9, ]+)\\)", Pattern.MULTILINE);
    private static final Pattern CHECK = Pattern.compile("^ {4}CONSTRAINT ([a-z_0-9]+) CHECK \\((.+)\\),?$",
            Pattern.MULTILINE);

    private static final Pattern ALTER = Pattern.compile("ALTER TABLE (sanitation_[a-z_]+)\n(.*?);", Pattern.DOTALL);
    private static final Pattern GENERATED = Pattern.compile(" GENERATED ALWAYS AS \\((.+)\\) STORED");
    private static final Pattern FOREIGN = Pattern.compile(
            "^ {4}CONSTRAINT ([a-z_0-9]+) FOREIGN KEY \\(([a-z_0-9, ]+)\\) REFERENCES "
                    + "(sanitation_[a-z_]+)\\(([a-z_0-9, ]+)\\),?$", Pattern.MULTILINE);

    private static final Map<String, String> REVIEW_ENUM_COLUMNS = Map.of(
            "ck_review_decision", "decision",
            "ck_review_attr_origin", "attribution_origin",
            "ck_review_attr_state", "attribution_state");
    private static final Set<String> SPATIAL_POSITION_CHECKS = Set.of(
            "ck_plv_position", "ck_splv_position");
    private static final Pattern ENUM_IN = Pattern.compile(
            "(?:`([a-z_]+)`|([a-z_]+))\\s+(?i:IN)\\s*\\((.*)\\)");
    private static final Pattern ENUM_VALUE = Pattern.compile(
            "(?:_utf8mb4\\s*)?'([A-Za-z_0-9]+)'|_utf8mb4\\s*\\\\'([A-Za-z_0-9]+)\\\\'");

    private record TableDefinition(Map<String, String> columns, Map<String, String> indexes,
                                   Map<String, String> checks, Map<String, String> generated, Map<String, String> foreignKeys) { }
    private Runner() { }

    public static void main(String[] arguments) {
        System.exit(run(arguments, System.getenv()));
    }

    static int run(String[] arguments, Map<String, String> env) {
        if (arguments.length != 3 || !("validate".equals(arguments[0]) || "migrate".equals(arguments[0])
                || ("baseline".equals(arguments[0]) && Set.of("lab", "weighing", "base", "review", "collection", "delivery", "billing", "tracklab", "exceptionlab", "settlementlab", "routelab", "spatiallab", "geofencelab").contains(arguments[1])))) {
            System.err.println("Usage: Runner validate|migrate ingest|business|track|lab|weighing|base|review|collection|delivery|billing|tracklab|exceptionlab|settlementlab|routelab|spatiallab|geofencelab <migration-root>; baseline lab|weighing|base|review|collection|delivery|billing|tracklab|exceptionlab|settlementlab|routelab|spatiallab|geofencelab <migration-root>");
            return 2;
        }
        String phase = "target";
        try {
            Target target = Target.from(env, arguments[1], "migrator");
            phase = "input-files";
            Path root = Path.of(arguments[2]).toRealPath();
            Path location = root.resolve(target.singleSchema() ? "sanitation" : target.domain()).toRealPath();
            if (!Files.isDirectory(location) || !location.getParent().equals(root)) {
                throw new IllegalArgumentException("Expected a direct migration directory for the selected domain");
            }
            try (var files = Files.list(location)) {
                if (files.anyMatch(p -> !Files.isRegularFile(p) || Files.isSymbolicLink(p)
                        || (p.getFileName().toString().endsWith(".sql") &&
                        !p.getFileName().toString().matches("V[0-9]+__[a-z0-9_]+\\.sql")))) {
                    throw new IllegalArgumentException("Only direct V<integer>__<description>.sql migrations are allowed");
                }
            }
            if (target.singleSchema()) {
                if (!LAB_HISTORY.equals(env.get(target.historyKey()))) {
                    throw new IllegalArgumentException("Expected exact isolated history table");
                }
                try (var files = Files.list(location)) {
                    var scripts = new HashSet<>(files.map(p -> p.getFileName().toString())
                            .filter(n -> n.endsWith(".sql")).toList());
                    int count = scripts.size();
                    if (count < target.migrationLimit() || count > SCRIPTS.size()
                            || !scripts.equals(new HashSet<>(SCRIPTS.subList(0, count)))) {
                        throw new IllegalArgumentException("Unexpected single-schema migration files");
                    }
                }
                phase = "catalog";
                verifyCatalog(target, arguments[0], location);
            }
            Flyway flyway = configured(target, location);
            if ("baseline".equals(arguments[0])) {
                phase = "baseline-0";
                flyway.baseline();
                System.out.println("sanitation_lab explicitly baselined at 0");
                return 0;
            }
            phase = "validate";
            flyway.validate();
            if ("migrate".equals(arguments[0])) {
                phase = "migrate";
                var result = flyway.migrate();
                phase = "validate-after-migrate";
                configured(target, location, false).validate();
                if (target.singleSchema()) {
                    phase = "catalog-after-migrate";
                    verifyCatalog(target, "validate", location);
                }
                System.out.printf("%s applied=%d target=%s%n", target.schema(), result.migrationsExecuted,
                        result.targetSchemaVersion);
            } else {
                System.out.printf("%s validated%n", target.schema());
            }
            return 0;
        } catch (IOException | IllegalArgumentException | SQLException e) {
            diagnostic("Input refused", phase, e);
            return 2;
        } catch (FlywayException e) {
            diagnostic("Migration or validation refused", phase, e);
            return 1;
        }
    }

    private static void diagnostic(String prefix, String phase, Exception failure) {
        var types = new java.util.ArrayList<String>();
        SQLException sql = null;
        for (Throwable cause = failure; cause != null && types.size() < 12; cause = cause.getCause()) {
            types.add(cause.getClass().getSimpleName());
            if (sql == null && cause instanceof SQLException problem) {
                sql = problem;
            }
        }
        String state = sql == null ? null : sql.getSQLState();
        System.err.printf("%s: phase=%s type=%s SQLState=%s vendorCode=%s migrationVersion=NOT_AVAILABLE%n",
                prefix, phase, String.join("/", types),
                state != null && state.matches("[0-9A-Z]{5}") ? state : "UNKNOWN",
                sql == null ? "UNKNOWN" : sql.getErrorCode());
    }

    private static void verifyCatalog(Target target, String action, Path location) throws SQLException, IOException {
        Map<String, TableDefinition> schema = expectedSchema(location, 2);
        try (var connection = target.connect();
             var statement = connection.createStatement()) {
            var tables = new HashSet<String>();
            try (var rows = statement.executeQuery("SELECT TABLE_NAME FROM information_schema.TABLES "
                    + "WHERE TABLE_SCHEMA = DATABASE()")) {
                while (rows.next()) {
                    tables.add(rows.getString(1));
                }
            }
            boolean history = tables.contains(LAB_HISTORY);
            boolean unknownHistory = tables.stream().anyMatch(t -> t.toLowerCase(java.util.Locale.ROOT)
                    .contains("flyway") && !LAB_HISTORY.equals(t));
            boolean hasSanitation = tables.stream().anyMatch(t -> t.startsWith("sanitation_"));
            var ruoyi = Set.of("system_users", "system_role", "infra_config");
            if (unknownHistory) {
                throw new IllegalArgumentException("Conflicting migration history");
            }
            if ("baseline".equals(action)) {
                if (history || hasSanitation || !tables.containsAll(ruoyi)) {
                    throw new IllegalArgumentException("Unexpected baseline catalog state");
                }
                return;
            }
            if (!history) {
                if (!tables.isEmpty() || target.migrationLimit() >= 4) {
                    throw new IllegalArgumentException("Expected a blank uninitialized catalog");
                }
                return;
            }
            var versions = new java.util.ArrayList<Integer>();
            try (var rows = statement.executeQuery("SELECT installed_rank,version,type,script,success FROM "
                    + LAB_HISTORY + " ORDER BY installed_rank")) {
                while (rows.next()) {
                    String version = rows.getString("version");
                    String type = rows.getString("type");
                    String script = rows.getString("script");
                    if (!rows.getBoolean("success") || rows.getInt("installed_rank") != versions.size() + 1
                            || version == null || !version.matches("0{0,3}[0-9]|0{0,2}1[0-4]")) {
                        throw new IllegalArgumentException("Invalid migration history row");
                    }
                    int number = Integer.parseInt(version);
                    if (number > target.migrationLimit() || (number == 0 && (!versions.isEmpty() || !"BASELINE".equals(type)))
                            || (number > 0 && (!"SQL".equals(type) || !SCRIPTS.get(number - 1).equals(script)))) {
                        throw new IllegalArgumentException("Unexpected migration history item");
                    }
                    versions.add(number);
                }
            }
            boolean based = !versions.isEmpty() && versions.get(0) == 0;
            var applied = versions.subList(based ? 1 : 0, versions.size());
            if (versions.isEmpty() || target.migrationLimit() >= 4 && !based
                    || !applied.equals(java.util.stream.IntStream.rangeClosed(1, applied.size()).boxed().toList())) {
                throw new IllegalArgumentException("Unexpected migration sequence");
            }
            var expected = new HashSet<String>();
            if (applied.contains(1)) expected.addAll(DEVICE_TABLES);
            if (applied.contains(2)) expected.addAll(INGEST_TABLES);
            if (applied.contains(3)) {
                expected.addAll(WEIGHING_TABLES);
                schema = expectedSchema(location, applied.size());
            }
            if (applied.contains(4)) {
                expected.addAll(BASE_TABLES);
            }
            if (applied.contains(5)) {
                expected.addAll(REVIEW_TABLES);
            }
            if (applied.contains(6)) {
                expected.addAll(COLLECTION_TABLES);
            }
            if (applied.contains(7)) {
                expected.addAll(DELIVERY_TABLES);
            }
            if (applied.contains(8)) {
                expected.addAll(BILLING_TABLES);
            }
            if (applied.contains(9)) {
                expected.addAll(TRACKLAB_TABLES);
            }
            if (applied.contains(10)) {
                expected.addAll(EXCEPTION_TABLES);
            }
            if (applied.contains(11)) {
                expected.addAll(SETTLEMENT_TABLES);
            }
            if (applied.contains(12)) {
                expected.addAll(ROUTE_SCHEDULE_TABLES);
            }
            if (applied.contains(13)) {
                expected.addAll(SPATIAL_TABLES);
            }
            if (applied.contains(14)) {
                expected.addAll(GEOFENCE_TABLES);
            }
            var actual = new HashSet<String>();
            tables.stream().filter(t -> t.startsWith("sanitation_")).forEach(actual::add);
            if (!actual.equals(expected) || (based && !tables.containsAll(ruoyi))
                    || (!based && tables.size() != expected.size() + 1)) {
                throw new IllegalArgumentException("Business tables and migration history disagree");
            }
            for (String table : expected) {
                requireStructure(connection, table, schema.get(table));
            }
        }
    }

    private static TableDefinition readDefinition(String body, TableDefinition prior) {
        var columns = new HashMap<String, String>(prior.columns());
        var generated = new HashMap<String, String>(prior.generated());
        var definitions = COLUMN.matcher(body);
        while (definitions.find()) {
            String name = definitions.group(1);
            String tail = definitions.group(3);
            columns.put(name, definitions.group(2).toLowerCase(Locale.ROOT)
                    + (tail.contains("NOT NULL") ? ":NO" : ":YES"));
            var expression = GENERATED.matcher(tail);
            if (expression.find()) generated.put(name, canonicalCheck(expression.group(1)));
        }
        var indexes = new HashMap<String, String>(prior.indexes());
        var keys = INDEX.matcher(body);
        while (keys.find()) {
            boolean primary = keys.group(1) != null;
            indexes.put(primary ? "PRIMARY" : keys.group(3), (primary || keys.group(2) != null ? "0:" : "1:")
                    + keys.group(4).replace(" ", ""));
        }
        var checks = new HashMap<String, String>(prior.checks());
        var constraints = CHECK.matcher(body);
        while (constraints.find()) {
            checks.put(constraints.group(1), canonicalConstraint(constraints.group(1), constraints.group(2)));
        }
        var foreignKeys = new HashMap<String, String>(prior.foreignKeys());
        var references = FOREIGN.matcher(body);
        while (references.find()) {
            foreignKeys.put(references.group(1), references.group(2).replace(" ", "") + ":"
                    + references.group(3) + ":" + references.group(4).replace(" ", "") + ":NO ACTION:NO ACTION");
        }
        return new TableDefinition(columns, indexes, checks, generated, foreignKeys);
    }

    private static Map<String, TableDefinition> expectedSchema(Path location, int level) throws IOException {
        var tables = new HashMap<String, TableDefinition>();
        var files = SCRIPTS.subList(0, level);
        var empty = new TableDefinition(Map.of(), Map.of(), Map.of(), Map.of(), Map.of());
        for (String file : files) {
            var ddl = TABLE.matcher(Files.readString(location.resolve(file)));
            while (ddl.find()) {
                tables.put(ddl.group(1), readDefinition(ddl.group(2), empty));
            }
        }
        var expected = new HashSet<>(DEVICE_TABLES);
        expected.addAll(INGEST_TABLES);
        if (level >= 3) {
            expected.addAll(WEIGHING_TABLES);
            var outbox = tables.get("sanitation_ingest_outbox");
            var columns = new HashMap<>(outbox.columns());
            columns.put("attempt_count", "int:NO");
            columns.put("next_retry_at", "datetime(3):YES");
            columns.put("claim_token", "varbinary(64):YES");
            columns.put("claim_until", "datetime(3):YES");
            columns.put("published_at", "datetime(3):YES");
            columns.put("last_error_code", "varchar(64):YES");
            var indexes = new HashMap<>(outbox.indexes());
            indexes.put("ix_outbox_pending", "1:tenant_id,status,next_retry_at,id");
            indexes.put("ix_outbox_claim", "1:tenant_id,status,claim_until,id");
            tables.put("sanitation_ingest_outbox", new TableDefinition(columns, indexes, outbox.checks(), outbox.generated(), outbox.foreignKeys()));
        }
        if (level >= 4) {
            expected.addAll(BASE_TABLES);
            var additions = ALTER.matcher(Files.readString(location.resolve(BASE_MIGRATION)));
            var altered = new HashSet<String>();
            while (additions.find()) {
                String table = additions.group(1);
                if (!Set.of("sanitation_weighing_record", "sanitation_weighing_detail").contains(table)
                        || !altered.add(table)) {
                    throw new IllegalArgumentException("Unexpected V0004 alteration");
                }
                tables.put(table, readDefinition(additions.group(2).replaceAll(
                        "(?m)^ {4}(?:ADD COLUMN|ADD) ", "    "), tables.get(table)));
            }
            if (altered.size() != 2) throw new IllegalArgumentException("Missing V0004 alterations");
        }
        if (level >= 5) {
            expected.addAll(REVIEW_TABLES);
        }
        if (level >= 6) {
            expected.addAll(COLLECTION_TABLES);
        }
        if (level >= 7) {
            expected.addAll(DELIVERY_TABLES);
        }
        if (level >= 8) {
            expected.addAll(BILLING_TABLES);
        }
        if (level >= 9) {
            expected.addAll(TRACKLAB_TABLES);
        }
        if (level >= 10) {
            expected.addAll(EXCEPTION_TABLES);
        }
        if (level >= 11) {
            expected.addAll(SETTLEMENT_TABLES);
        }
        if (level >= 12) {
            expected.addAll(ROUTE_SCHEDULE_TABLES);
        }
        if (level >= 13) {
            expected.addAll(SPATIAL_TABLES);
        }
        if (level >= 14) {
            expected.addAll(GEOFENCE_TABLES);
        }
        if (!tables.keySet().equals(expected) || tables.values().stream().anyMatch(t -> t.columns().isEmpty()
                || !t.indexes().containsKey("PRIMARY"))) {
            throw new IllegalArgumentException("Unexpected migration table definitions");
        }
        return tables;
    }

    private static String canonicalCheck(String clause) {
        // MySQL stores CHECK string literals with backslash-escaped quotes and, for ASCII
        // columns compared against UTF-8 literals, an explicit character-set introducer.
        // Normalize only that representation; column names, operators, values and order stay exact.
        return clause.replaceAll("\\\\+'", "'")
                .replaceAll("(?i)_(?:utf8mb4|ascii|utf8mb3)(?=')", "")
                .replaceAll("[`()\\s]", "").toLowerCase(Locale.ROOT).replace("b'0'", "0x00");
    }

    private static String canonicalConstraint(String name, String clause) {
        String column = REVIEW_ENUM_COLUMNS.get(name);
        if (column == null) {
            String canonical = canonicalCheck(clause);
            if (SPATIAL_POSITION_CHECKS.contains(name)) {
                canonical = canonical.replace(
                        "andnotlongitude=0andlatitude=0and",
                        "andlongitude<>0orlatitude<>0and");
            }
            return canonical;
        }
        String expression = clause.strip();
        // MySQL reports a surrounding pair of parentheses and explicit character-set introducers.
        if (expression.startsWith("(") && expression.endsWith(")")) {
            expression = expression.substring(1, expression.length() - 1).strip();
        }
        var predicate = ENUM_IN.matcher(expression);
        if (!predicate.matches() || !(column.equals(predicate.group(1)) || column.equals(predicate.group(2)))) {
            throw new IllegalArgumentException("Unexpected review enum predicate: " + name);
        }
        var values = new java.util.ArrayList<String>();
        for (String token : predicate.group(3).split(",", -1)) {
            var literal = ENUM_VALUE.matcher(token.strip());
            if (!literal.matches()) throw new IllegalArgumentException("Unexpected review enum literal: " + name);
            values.add(literal.group(1) == null ? literal.group(2) : literal.group(1));
        }
        values.sort(String::compareTo);
        return column + " IN (" + String.join(",", values) + ")";
    }

    private static boolean reviewEnumColumn(String table, String column) {
        return "sanitation_weighing_review".equals(table) && "decision".equals(column)
                || "sanitation_weighing_review_detail".equals(table)
                && Set.of("attribution_origin", "attribution_state").contains(column);
    }

    private static void requireStructure(Connection connection, String table, TableDefinition expected)
            throws SQLException {
        if (!IDENTIFIER.matcher(table).matches()) throw new IllegalArgumentException("Invalid table name");
        try (var query = connection.prepareStatement(
                "SELECT C.COLUMN_NAME,C.COLUMN_TYPE,C.IS_NULLABLE,T.ENGINE,C.GENERATION_EXPRESSION,C.EXTRA,C.COLLATION_NAME,C.CHARACTER_SET_NAME FROM information_schema.COLUMNS C "
                        + "JOIN information_schema.TABLES T USING (TABLE_SCHEMA,TABLE_NAME) "
                        + "WHERE C.TABLE_SCHEMA=DATABASE() AND C.TABLE_NAME=?")) {
            query.setString(1, table);
            var actual = new HashMap<String, String>();
            var generated = new HashMap<String, String>();
            try (var rows = query.executeQuery()) {
                while (rows.next()) {
                    if (!"InnoDB".equals(rows.getString(4))) {
                        throw new IllegalArgumentException("Unexpected table engine");
                    }
                    actual.put(rows.getString(1), rows.getString(2).toLowerCase(Locale.ROOT) + ":" + rows.getString(3));
                    String expression = rows.getString(5);
                    if (expression != null && !expression.isEmpty()) {
                        if (!"STORED GENERATED".equals(rows.getString(6))) {
                            throw new IllegalArgumentException("Unexpected generated column storage: " + table);
                        }
                        generated.put(rows.getString(1), canonicalCheck(expression));
                    }
                    String column = rows.getString(1);
                    boolean asciiBinRequired = "sanitation_rfid_binding".equals(table) && "identification_type".equals(column)
                            || "identification_namespace".equals(column)
                            || "sanitation_weighing_review".equals(table)
                            && Set.of("request_id", "request_sha256").contains(column)
                            || "sanitation_collection_task_point".equals(table) && "point_key".equals(column)
                            || "sanitation_collection_task_log".equals(table)
                            && Set.of("request_id", "request_sha256").contains(column)
                            || "sanitation_disposal_facility".equals(table) && "facility_code".equals(column)
                            || "sanitation_delivery_revision".equals(table) && "basis_sha256".equals(column)
                            || "sanitation_delivery_attachment".equals(table) && "sha256".equals(column)
                            || "sanitation_delivery_log".equals(table)
                            && Set.of("request_id", "request_sha256").contains(column)
                            || "sanitation_billing_run".equals(table) && "basis_sha256".equals(column)
                            || "sanitation_billing_claim".equals(table) && "source_sha256".equals(column)
                            || "sanitation_billing_basis".equals(table) && "source_key".equals(column)
                            || "sanitation_billing_command".equals(table)
                            && Set.of("request_id", "request_sha256", "action").contains(column)
                            || "sanitation_operation_exception".equals(table)
                            && Set.of("source_type", "exception_type", "source_version", "source_sha256").contains(column)
                            || "sanitation_operation_exception_log".equals(table)
                            && Set.of("request_id", "request_sha256", "action_type").contains(column)
                            || "sanitation_billing_customer_grant".equals(table)
                            && Set.of("grant_request_id", "grant_request_sha256", "revoke_request_id", "revoke_request_sha256").contains(column)
                            || "sanitation_billing_bill_settlement_log".equals(table)
                            && Set.of("request_id", "request_sha256").contains(column)
                            || Set.of("sanitation_collection_route_version", "sanitation_collection_schedule_version")
                            .contains(table) && Set.of("request_id", "request_sha256").contains(column)
                            || "sanitation_collection_route_point".equals(table) && "point_key".equals(column)
                            || "sanitation_collection_generation".equals(table) && "request_id".equals(column)
                            || SPATIAL_TABLES.contains(table)
                            && Set.of("source_provider", "request_id", "request_sha256").contains(column)
                            || "sanitation_geofence".equals(table) && "geofence_code".equals(column)
                            || "sanitation_geofence_version".equals(table)
                            && Set.of("polygon_json", "source_provider", "request_id", "request_sha256").contains(column);
                    if ("sanitation_billing_line".equals(table) && "adjustment_ref".equals(column)
                            && !("utf8mb4".equals(rows.getString(8)) && "utf8mb4_bin".equals(rows.getString(7)))) {
                        throw new IllegalArgumentException("Unexpected billing adjustment reference collation");
                    }
                    if (asciiBinRequired && !("ascii_bin".equals(rows.getString(7)) && "ascii".equals(rows.getString(8)))) {
                        throw new IllegalArgumentException("Unexpected binary collation: " + table + "." + column);
                    }
                    if (reviewEnumColumn(table, column)
                            && !("utf8mb4".equals(rows.getString(8)) && "utf8mb4_unicode_ci".equals(rows.getString(7)))) {
                        throw new IllegalArgumentException("Unexpected review enum collation: " + table + "." + column);
                    }
                }
            }
            if (!actual.equals(expected.columns()) || !generated.equals(expected.generated())) {
                throw new IllegalArgumentException("Unexpected migrated column definitions: " + table);
            }
        }
        try (var query = connection.prepareStatement(
                "SELECT INDEX_NAME, NON_UNIQUE, COLUMN_NAME, SUB_PART, EXPRESSION FROM information_schema.STATISTICS "
                        + "WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=? ORDER BY INDEX_NAME,SEQ_IN_INDEX")) {
            query.setString(1, table);
            var actual = new HashMap<String, String>();
            try (var rows = query.executeQuery()) {
                while (rows.next()) {
                    String key = rows.getString(1);
                    String column = rows.getString(3);
                    if (column == null || rows.getObject(4) != null || rows.getObject(5) != null) {
                        throw new IllegalArgumentException("Unexpected partial or functional index");
                    }
                    actual.compute(key, (k, value) -> value == null ? column : value + "," + column);
                }
            }
            try (var rows = query.executeQuery()) {
                var prefixed = new HashSet<String>();
                while (rows.next()) {
                    String key = rows.getString(1);
                    if (prefixed.add(key)) actual.put(key, rows.getInt(2) + ":" + actual.get(key));
                }
            }
            if (!actual.equals(expected.indexes())) throw new IllegalArgumentException("Unexpected migrated indexes");
        }
        try (var query = connection.prepareStatement("SELECT T.CONSTRAINT_NAME,C.CHECK_CLAUSE,T.ENFORCED "
                + "FROM information_schema.TABLE_CONSTRAINTS T JOIN information_schema.CHECK_CONSTRAINTS C "
                + "USING (CONSTRAINT_SCHEMA,CONSTRAINT_NAME) WHERE T.TABLE_SCHEMA=DATABASE() AND T.TABLE_NAME=?")) {
            query.setString(1, table);
            var actual = new HashMap<String, String>();
            try (var rows = query.executeQuery()) {
                while (rows.next()) {
                    if (!"YES".equals(rows.getString(3))) throw new IllegalArgumentException("Disabled check constraint");
                    actual.put(rows.getString(1), canonicalConstraint(rows.getString(1), rows.getString(2)));
                }
            }
            if (!actual.equals(expected.checks())) throw new IllegalArgumentException("Unexpected check constraints");
        }
        try (var query = connection.prepareStatement("""
                SELECT k.CONSTRAINT_NAME, GROUP_CONCAT(k.COLUMN_NAME ORDER BY k.ORDINAL_POSITION),
                       k.REFERENCED_TABLE_NAME, GROUP_CONCAT(k.REFERENCED_COLUMN_NAME ORDER BY k.ORDINAL_POSITION),
                       r.UPDATE_RULE, r.DELETE_RULE
                  FROM information_schema.KEY_COLUMN_USAGE k
                  JOIN information_schema.REFERENTIAL_CONSTRAINTS r
                    ON r.CONSTRAINT_SCHEMA = k.CONSTRAINT_SCHEMA AND r.CONSTRAINT_NAME = k.CONSTRAINT_NAME
                   AND r.TABLE_NAME = k.TABLE_NAME
                 WHERE k.TABLE_SCHEMA=DATABASE() AND k.TABLE_NAME=?
                   AND k.REFERENCED_TABLE_SCHEMA=DATABASE()
                 GROUP BY k.CONSTRAINT_NAME,k.REFERENCED_TABLE_NAME,r.UPDATE_RULE,r.DELETE_RULE
                """)) {
            query.setString(1, table);
            var actual = new HashMap<String, String>();
            try (var rows = query.executeQuery()) {
                while (rows.next()) {
                    actual.put(rows.getString(1), String.join(":", rows.getString(2), rows.getString(3),
                            rows.getString(4), rows.getString(5), rows.getString(6)));
                }
            }
            if (!actual.equals(expected.foreignKeys())) {
                throw new IllegalArgumentException("Unexpected migrated foreign keys: " + table);
            }
        }
    }

    static Flyway configured(Target target, Path location) {
        return configured(target, location, true);
    }

    private static Flyway configured(Target target, Path location, boolean pendingAllowed) {
        // Verify each physical connection opened by Flyway, avoiding a separate preflight race.
        var source = new com.mysql.cj.jdbc.MysqlDataSource() {
            @Override
            public Connection getConnection(String user, String secret) throws SQLException {
                Connection connection = super.getConnection(user, secret);
                try {
                    target.verify(connection);
                    return connection;
                } catch (SQLException | RuntimeException e) {
                    connection.close();
                    throw e;
                }
            }
        };
        source.setURL(target.url());
        source.setUser(target.account());
        source.setPassword(target.password());
        var config = Flyway.configure().dataSource(source).schemas(target.schema()).defaultSchema(target.schema())
                .locations("filesystem:" + location).table(target.singleSchema() ? LAB_HISTORY : "flyway_schema_history")
                .baselineVersion(target.singleSchema() ? "0" : "1").createSchemas(false)
                .cleanDisabled(true).baselineOnMigrate(false).outOfOrder(false).validateMigrationNaming(true)
                .ignoreMigrationPatterns(pendingAllowed ? new String[]{"*:pending"} : new String[0])
                .lockRetryCount(15);
        if (target.singleSchema()) config.target(Integer.toString(target.migrationLimit()));
        return config.load();
    }
}
