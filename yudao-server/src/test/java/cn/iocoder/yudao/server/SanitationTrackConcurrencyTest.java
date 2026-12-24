package cn.iocoder.yudao.server;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.Objects;

import static cn.iocoder.yudao.server.SanitationTrackIntegrationTest.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G20_RACE_TEST", matches = "enabled")
class SanitationTrackConcurrencyTest {
    @Test
    void latestShowsTheWinnerOfTheIsolatedConcurrentFixture() throws Exception {
        var vehicles = data(request(LATEST, 1301, login(13401, 1301), null)).path("list");
        for (var vehicle : vehicles) {
            if (!"13304".equals(vehicle.path("vehicleId").asText())) continue;
            var point = vehicle.path("position");
            assertEquals(Objects.requireNonNull(System.getenv("ENG002G20_RACE_WINNER")), point.path("eventId").asText());
            assertEquals(2, point.path("sourceKind").asInt(-1));
            return;
        }
        fail("The authorized fixture vehicle is missing");
    }
}
