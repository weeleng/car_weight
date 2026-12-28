package cn.iocoder.sanitation.tools;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

record Target(String domain, String url, String uuid, String account, String password) {
    static final Set<String> DOMAINS = Set.of("ingest", "business", "track");
    static final String MARKER = "eng002c02-isolated";

    static Target from(Map<String, String> env, String domain, String role) {
        if (Set.of("lab", "weighing", "base", "review", "collection", "delivery", "billing", "tracklab", "exceptionlab", "settlementlab", "routelab", "spatiallab", "geofencelab").contains(domain)) {
            return singleSchema(env, role, domain);
        }
        if (!DOMAINS.contains(domain) || !"isolated".equals(env.get("ENG002C_ENV"))) {
            throw new IllegalArgumentException("Choose an approved domain and ENG002C_ENV=isolated");
        }
        String prefix = "ENG002C_" + domain.toUpperCase(Locale.ROOT) + "_";
        String base = env.getOrDefault(prefix + "URL", "");
        var match = Pattern.compile("jdbc:mysql://127\\.0\\.0\\.1:([1-9][0-9]{0,4})/sanitation_" + domain).matcher(base);
        if (!match.matches() || Integer.parseInt(match.group(1)) > 65535 || "3306".equals(match.group(1))) {
            throw new IllegalArgumentException("Expected loopback lab URL and exact sanitation_" + domain + " catalog");
        }
        String uuid = env.getOrDefault(prefix + "UUID", "");
        String password = env.getOrDefault(prefix + role.toUpperCase(Locale.ROOT) + "_PASSWORD", "");
        if (!uuid.matches("[0-9a-f-]{36}") || !password.matches("[0-9a-f]{32,128}")) {
            throw new IllegalArgumentException("Missing isolated server identity or generated account secret");
        }
        return new Target(domain, base + "?sslMode=DISABLED&allowPublicKeyRetrieval=true&connectTimeout=3000"
                + "&connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true&preserveInstants=true",
                uuid, "san_" + domain + "_" + role, password);
    }

    private static Target singleSchema(Map<String, String> env, String role, String domain) {
        String prefix = schemaPrefix(domain);
        String marker = singleSchemaMarker(domain);
        if (!marker.equals(env.get(prefix + "ENV")) || !"migrator".equals(role)) {
            throw new IllegalArgumentException("Single-schema migration requires the isolated marker and migration role");
        }
        String url = env.getOrDefault(prefix + "URL", "");
        var match = Pattern.compile("jdbc:mysql://127\\.0\\.0\\.1:([1-9][0-9]{3,4})/sanitation_lab").matcher(url);
        if (!match.matches()) {
            throw new IllegalArgumentException("Expected the isolated loopback catalog");
        }
        int port = Integer.parseInt(match.group(1));
        if (port <= 1024 || port > 65535 || port == 3306) {
            throw new IllegalArgumentException("Expected a non-default unprivileged lab port");
        }
        String uuid = env.getOrDefault(prefix + "UUID", "");
        String password = env.getOrDefault(prefix + "MIGRATOR_PASSWORD", "");
        if (!uuid.matches("[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}")
                || !password.matches("[0-9a-f]{32,128}")) {
            throw new IllegalArgumentException("Missing isolated identity or generated secret");
        }
        return new Target(domain, url + "?sslMode=REQUIRED&connectTimeout=3000&socketTimeout=30000"
                + "&connectionTimeZone=UTC&preserveInstants=true", uuid, "lab_migrate", password);
    }

    private static String schemaPrefix(String domain) {
        return switch (domain) {
            case "lab" -> "ENG002G12_";
            case "weighing" -> "ENG002G13_";
            case "base" -> "ENG002G14_";
            case "review" -> "ENG002G15_";
            case "collection" -> "ENG002G17_";
            case "delivery" -> "ENG002G18_";
            case "billing" -> "ENG002G19_";
            case "tracklab" -> "ENG002G20_";
            case "exceptionlab" -> "ENG002G22_";
            case "settlementlab" -> "ENG002G23_";
            case "routelab" -> "ENG002G24_";
            case "spatiallab" -> "ENG002G25_";
            case "geofencelab" -> "ENG002G26_";
            default -> throw new IllegalArgumentException("Not an isolated single-schema target");
        };
    }

    private static String singleSchemaMarker(String domain) {
        return switch (domain) {
            case "lab" -> "eng002g12-isolated";
            case "weighing" -> "eng002g13-isolated";
            case "base" -> "eng002g14-isolated";
            case "review" -> "eng002g15-isolated";
            case "collection" -> "eng002g17-isolated";
            case "delivery" -> "eng002g18-isolated";
            case "billing" -> "eng002g19-isolated";
            case "tracklab" -> "eng002g20-isolated";
            case "exceptionlab" -> "eng002g22-isolated";
            case "settlementlab" -> "eng002g23-isolated";
            case "routelab" -> "eng002g24-isolated";
            case "spatiallab" -> "eng002g25-isolated";
            case "geofencelab" -> "eng002g26-isolated";
            default -> throw new IllegalArgumentException("Not an isolated single-schema target");
        };
    }

    boolean singleSchema() {
        return migrationLimit() > 0;
    }

    int migrationLimit() {
        return switch (domain) {
            case "lab" -> 2;
            case "weighing" -> 3;
            case "base" -> 4;
            case "review" -> 5;
            case "collection" -> 6;
            case "delivery" -> 7;
            case "billing" -> 8;
            case "tracklab" -> 9;
            case "exceptionlab" -> 10;
            case "settlementlab" -> 11;
            case "routelab" -> 12;
            case "spatiallab" -> 13;
            case "geofencelab" -> 14;
            default -> 0;
        };
    }

    String historyKey() {
        return schemaPrefix(domain) + "HISTORY";
    }

    private String marker() {
        return singleSchema() ? singleSchemaMarker(domain) : MARKER;
    }

    @Override
    public String toString() {
        return schema() + " [" + account + "]";
    }

    String schema() {
        return singleSchema() ? "sanitation_lab" : "sanitation_" + domain;
    }

    Connection connect() throws SQLException {
        Connection connection = DriverManager.getConnection(url, account, password);
        try {
            verify(connection);
            return connection;
        } catch (SQLException | RuntimeException e) {
            connection.close();
            throw e;
        }
    }

    void verify(Connection connection) throws SQLException {
        try (var statement = connection.createStatement();
             var row = statement.executeQuery("SELECT DATABASE(), VERSION(), @@report_host, @@server_uuid, CURRENT_USER(), @@session.time_zone, @@global.time_zone")) {
            if (!row.next() || !schema().equals(row.getString(1)) || !row.getString(2).startsWith("8.4.")
                    || !marker().equals(row.getString(3))
                    || !uuid.equals(row.getString(4))
                    || !(singleSchema() ? (account + "@%").equals(row.getString(5)) : row.getString(5).startsWith(account + "@"))
                    || !"+00:00".equals(row.getString(6))
                    || (singleSchema() && !"+00:00".equals(row.getString(7)))) {
                throw new SQLException("Catalog, server identity, account or UTC session does not match the lab target");
            }
        }
    }
}
