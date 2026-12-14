package cn.iocoder.sanitation.tools;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SingleSchemaMigrationTest {
    private static Map<String, String> config() {
        return new HashMap<>(Map.of(
                "ENG002G12_ENV", "eng002g12-isolated",
                "ENG002G12_URL", "jdbc:mysql://127.0.0.1:32770/sanitation_lab",
                "ENG002G12_UUID", "abcd1234-a123-b456-c789-123456789012",
                "ENG002G12_MIGRATOR_PASSWORD", "0".repeat(64)));
    }

    @Test
    void requiresCanonicalIsolatedTargetAndMigrator() {
        var target = Target.from(config(), "lab", "migrator");
        assertEquals("sanitation_lab", target.schema());
        assertEquals("lab_migrate", target.account());
        assertTrue(target.url().contains("sslMode=REQUIRED"));
        assertThrows(IllegalArgumentException.class, () -> Target.from(config(), "lab", "runtime"));
        var env = config();
        env.put("ENG002G12_ENV", "local");
        assertThrows(IllegalArgumentException.class, () -> Target.from(env, "lab", "migrator"));
    }

    @Test
    void rejectsDefaultPortWrongProtocolCatalogAndExtraProperties() {
        var env = config();
        for (String value : new String[] {
                "jdbc:mysql://127.0.0.1:3306/sanitation_lab",
                "jdbc:mysql://localhost:32770/sanitation_lab",
                "jdbc:mysql://127.0.0.1:32770/sanitation_other",
                "jdbc:mysql://127.0.0.1:32770/sanitation_lab?sslMode=DISABLED"}) {
            env.put("ENG002G12_URL", value);
            assertThrows(IllegalArgumentException.class, () -> Target.from(env, "lab", "migrator"));
        }
    }

    @Test
    void rejectsInvalidUuidAndCredentialWithoutConnecting() {
        var env = config();
        env.put("ENG002G12_UUID", "not-an-instance-uuid");
        assertThrows(IllegalArgumentException.class, () -> Target.from(env, "lab", "migrator"));
        var missing = config();
        missing.remove("ENG002G12_MIGRATOR_PASSWORD");
        assertThrows(IllegalArgumentException.class, () -> Target.from(missing, "lab", "migrator"));
    }
}
