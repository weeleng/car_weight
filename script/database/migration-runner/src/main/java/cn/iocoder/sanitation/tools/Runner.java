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
    private static final Set<String> LAB_MIGRATIONS =
            Set.of("V0001__sanitation_device.sql", "V0002__sanitation_ingest.sql");
    private static final String WEIGHING_MIGRATION = "V0003__sanitation_weighing.sql";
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

    private record TableDefinition(Map<String, String> columns, Map<String, String> indexes,
                                   Map<String, String> checks) { }
    private Runner() { }

    public static void main(String[] arguments) {
        System.exit(run(arguments, System.getenv()));
    }

    static int run(String[] arguments, Map<String, String> env) {
        if (arguments.length != 3 || !("validate".equals(arguments[0]) || "migrate".equals(arguments[0])
                || ("baseline".equals(arguments[0]) && Set.of("lab", "weighing").contains(arguments[1])))) {
            System.err.println("Usage: Runner validate|migrate ingest|business|track|lab|weighing <migration-root>; baseline lab|weighing <migration-root>");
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
                if (!LAB_HISTORY.equals(env.get(target.weighing() ? "ENG002G13_HISTORY" : "ENG002G12_HISTORY"))) {
                    throw new IllegalArgumentException("Expected exact isolated history table");
                }
                try (var files = Files.list(location)) {
                    var migrations = files.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".sql")).toList();
                    var available = new HashSet<>(migrations);
                    var full = new HashSet<>(LAB_MIGRATIONS);
                    full.add(WEIGHING_MIGRATION);
                    if (!(available.equals(full) || !target.weighing() && available.equals(LAB_MIGRATIONS))) {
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
        Map<String, TableDefinition> schema = expectedSchema(location, false);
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
                if (!tables.isEmpty()) {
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
                            || version == null || !version.matches(target.weighing() ? "0{0,3}[0123]" : "0{0,3}[012]")) {
                        throw new IllegalArgumentException("Invalid migration history row");
                    }
                    int number = Integer.parseInt(version);
                    if ((number == 0 && (!versions.isEmpty() || !"BASELINE".equals(type)))
                            || (number > 0 && (!"SQL".equals(type) || !(LAB_MIGRATIONS.contains(script) || target.weighing() && WEIGHING_MIGRATION.equals(script))
                            || !script.startsWith("V000" + number + "__")))) {
                        throw new IllegalArgumentException("Unexpected migration history item");
                    }
                    versions.add(number);
                }
            }
            boolean based = !versions.isEmpty() && versions.get(0) == 0;
            var applied = versions.subList(based ? 1 : 0, versions.size());
            if (versions.isEmpty() || !(applied.isEmpty() || applied.equals(List.of(1)) || applied.equals(List.of(1, 2)) || target.weighing() && applied.equals(List.of(1, 2, 3)))) {
                throw new IllegalArgumentException("Unexpected migration sequence");
            }
            var expected = new HashSet<String>();
            if (applied.contains(1)) expected.addAll(DEVICE_TABLES);
            if (applied.contains(2)) expected.addAll(INGEST_TABLES);
            if (applied.contains(3)) {
                expected.addAll(WEIGHING_TABLES);
                schema = expectedSchema(location, true);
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

    private static Map<String, TableDefinition> expectedSchema(Path location, boolean weighing) throws IOException {
        var tables = new HashMap<String, TableDefinition>();
        var files = new HashSet<>(LAB_MIGRATIONS);
        if (weighing) files.add(WEIGHING_MIGRATION);
        for (String file : files) {
            var ddl = TABLE.matcher(Files.readString(location.resolve(file)));
            while (ddl.find()) {
                var columns = new HashMap<String, String>();
                var definitions = COLUMN.matcher(ddl.group(2));
                while (definitions.find()) {
                    columns.put(definitions.group(1), definitions.group(2).toLowerCase(Locale.ROOT)
                            + (definitions.group(3).contains("NOT NULL") ? ":NO" : ":YES"));
                }
                var indexes = new HashMap<String, String>();
                var keys = INDEX.matcher(ddl.group(2));
                while (keys.find()) {
                    boolean primary = keys.group(1) != null;
                    indexes.put(primary ? "PRIMARY" : keys.group(3), (primary || keys.group(2) != null ? "0:" : "1:")
                            + keys.group(4).replace(" ", ""));
                }
                var checks = new HashMap<String, String>();
                var constraints = CHECK.matcher(ddl.group(2));
                while (constraints.find()) {
                    checks.put(constraints.group(1), canonicalCheck(constraints.group(2)));
                }
                tables.put(ddl.group(1), new TableDefinition(columns, indexes, checks));
            }
        }
        var expected = new HashSet<>(DEVICE_TABLES);
        expected.addAll(INGEST_TABLES);
        if (weighing) {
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
            tables.put("sanitation_ingest_outbox", new TableDefinition(columns, indexes, outbox.checks()));
        }
        if (!tables.keySet().equals(expected) || tables.values().stream().anyMatch(t -> t.columns().isEmpty()
                || !t.indexes().containsKey("PRIMARY"))) {
            throw new IllegalArgumentException("Unexpected migration table definitions");
        }
        return tables;
    }

    private static String canonicalCheck(String clause) {
        return clause.replaceAll("[`()\\s]", "").toLowerCase(Locale.ROOT);
    }

    private static void requireStructure(Connection connection, String table, TableDefinition expected)
            throws SQLException {
        if (!IDENTIFIER.matcher(table).matches()) throw new IllegalArgumentException("Invalid table name");
        try (var query = connection.prepareStatement(
                "SELECT C.COLUMN_NAME,C.COLUMN_TYPE,C.IS_NULLABLE,T.ENGINE FROM information_schema.COLUMNS C "
                        + "JOIN information_schema.TABLES T USING (TABLE_SCHEMA,TABLE_NAME) "
                        + "WHERE C.TABLE_SCHEMA=DATABASE() AND C.TABLE_NAME=?")) {
            query.setString(1, table);
            var actual = new HashMap<String, String>();
            try (var rows = query.executeQuery()) {
                while (rows.next()) {
                    if (!"InnoDB".equals(rows.getString(4))) {
                        throw new IllegalArgumentException("Unexpected table engine");
                    }
                    actual.put(rows.getString(1), rows.getString(2).toLowerCase(Locale.ROOT) + ":" + rows.getString(3));
                }
            }
            if (!actual.equals(expected.columns())) throw new IllegalArgumentException("Unexpected migrated column definitions");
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
                    actual.put(rows.getString(1), canonicalCheck(rows.getString(2)));
                }
            }
            if (!actual.equals(expected.checks())) throw new IllegalArgumentException("Unexpected check constraints");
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
        if (target.singleSchema() && !target.weighing()) config.target("2");
        return config.load();
    }
}
