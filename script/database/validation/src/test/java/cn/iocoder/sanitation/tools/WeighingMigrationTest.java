package cn.iocoder.sanitation.tools;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class WeighingMigrationTest {
    @Test
    void weighingTargetRequiresItsOwnMarkerAndLoopback() {
        var env = new HashMap<>(Map.of(
                "ENG002G13_ENV", "eng002g13-isolated",
                "ENG002G13_URL", "jdbc:mysql://127.0.0.1:32770/sanitation_lab",
                "ENG002G13_UUID", "12345678-aaaa-bbbb-cccc-123456789abc",
                "ENG002G13_MIGRATOR_PASSWORD", "0".repeat(64)));
        var target = Target.from(env, "weighing", "migrator");
        assertEquals(3, target.migrationLimit());
        assertEquals("sanitation_lab", target.schema());
        assertEquals("lab_migrate", target.account());
        assertThrows(IllegalArgumentException.class, () -> Target.from(env, "lab", "migrator"));
        env.put("ENG002G13_URL", "jdbc:mysql://127.0.0.1:3306/sanitation_lab");
        assertThrows(IllegalArgumentException.class, () -> Target.from(env, "weighing", "migrator"));
    }
}
