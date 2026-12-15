package cn.iocoder.yudao.module.sanitation.operation.adapter.weighing;

import cn.iocoder.yudao.module.sanitation.operation.model.weighing.MeasurementStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

class MobaWeighingAdapterTest {
    @Test
    @EnabledIfSystemProperty(named = "eng002g13.samples", matches = ".+")
    void projectsOriginalWeightAndIdentificationWithoutInventingTimeOrOwnership() throws Exception {
        var adapter = new MobaWeighingAdapter();
        var a = adapter.project(1, 1301, 13201, 13301, Instant.EPOCH,
                fixed("sample-a.raw", "cc195cd9753b944bfe3e3d2350eba8dc60904e5a68a29241c5fbc8fbdeb7b5d7"));
        var b = adapter.project(2, 1301, 13202, 13302, Instant.EPOCH,
                fixed("sample-b.raw", "4cba112440095068ee182c970213f7f7fb6b7aad8c617a1c85013faacb05a725"));
        assertEquals(67000L, a.weights().grossGrams());
        assertEquals(7000L, a.weights().tareGrams());
        assertEquals(60000L, a.weights().netGrams());
        assertEquals(0L, b.weights().netGrams());
        assertEquals(1, a.bins().size());
        assertArrayEquals("D05B421400004000".getBytes(StandardCharsets.US_ASCII), a.bins().get(0).identificationValue());
        assertNull(a.bins().get(0).weights().netGrams());
        assertNull(a.bins().get(0).producerId());
        assertTrue(b.bins().isEmpty());
        for (var projected : new cn.iocoder.yudao.module.sanitation.operation.model.weighing.StandardWeighingEvent[]{a,b}) {
            assertNull(projected.occurredAt());
            assertNull(projected.sourceRecordAt());
            assertEquals(MeasurementStatus.UNVERIFIED, projected.status());
        }
    }

    private static byte[] fixed(String name, String expected) throws Exception {
        var dir = System.getProperty("eng002g13.samples");
        assertNotNull(dir);
        var bytes = Files.readAllBytes(Path.of(dir).resolve(name));
        assertEquals(expected, HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)));
        return bytes;
    }
}
