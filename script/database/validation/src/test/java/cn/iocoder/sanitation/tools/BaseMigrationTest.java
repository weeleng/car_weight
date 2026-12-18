package cn.iocoder.sanitation.tools;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BaseMigrationTest {
    @Test
    void requiresDedicatedIdentityAndLimitsHistoricalTargets() {
        var env = new HashMap<>(Map.of(
                "ENG002G14_ENV", "eng002g14-isolated",
                "ENG002G14_URL", "jdbc:mysql://127.0.0.1:32770/sanitation_lab",
                "ENG002G14_UUID", "12345678-aaaa-bbbb-cccc-123456789abc",
                "ENG002G14_MIGRATOR_PASSWORD", "0".repeat(64)));
        var target = Target.from(env, "base", "migrator");
        assertEquals(4, target.migrationLimit());
        assertEquals("ENG002G14_HISTORY", target.historyKey());
        assertEquals("sanitation_lab", target.schema());
        assertTrue(target.url().contains("sslMode=REQUIRED"));
        assertEquals("4", Runner.configured(target, Path.of("..")).getConfiguration().getTarget().getVersion());
        assertThrows(IllegalArgumentException.class, () -> Target.from(env, "weighing", "migrator"));
        env.put("ENG002G14_URL", "jdbc:mysql://127.0.0.1:3306/sanitation_lab");
        assertThrows(IllegalArgumentException.class, () -> Target.from(env, "base", "migrator"));
    }
}
