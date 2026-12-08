package cn.iocoder.yudao.module.sanitation.common.http;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FoundationCompositionTest {

    @Test
    void explicitAdapterInvocationPreservesOriginalAndTracksProjection() {
        var version = new ProtocolVersions(3, "shape-a", "external-version");
        var original = OriginalBytes.fromBase64("YWJj");
        var capturedVersion = new AtomicReference<String>();
        PlatformProtocolAdapter<WeightGrams> fixture = (bytes, eventVersion) -> {
            assertSame(original, bytes);
            capturedVersion.set(eventVersion);
            return new PlatformProtocolAdapter.Projection<>(WeightGrams.parse("1250"), "test-fixture");
        };
        assertNull(capturedVersion.get());
        var projection = fixture.project(original, version.deviceEventVersion());
        var parts = new OriginalEventParts<>(original, projection.value(), "test supplement",
                projection.transformationReference());
        assertEquals("external-version", capturedVersion.get());
        assertEquals("test-fixture", parts.transformationReference());
        assertEquals(1250, parts.projection().grams());
        assertSame(original, parts.original());
        assertTrue(Sha256Digest.fromHex("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad")
                .matches(parts.original()));
    }

    @Test
    void metadataSeparatesReferencesAndKeepsMissingReadingsMissing() {
        var request = new EventMetadata.RequestCorrelation("same-text");
        var event = new EventMetadata.SourceEventReference("same-text");
        var metadata = new EventMetadata(new ProtocolVersions(1, "sample", "device"), request, event, null, null);
        assertEquals(request.value(), event.value());
        assertNotEquals(request, event);
        assertNull(metadata.weight());
        assertNull(metadata.observedAt());
    }

    @Test
    void transportStatusDoesNotDictatePerEventResultAndListIsSnapshotted() {
        var items = new ArrayList<>(List.of("synthetic result", "second result"));
        var response = new ResponseParts<>(200, items);
        items.clear();
        assertEquals(200, response.httpStatus());
        assertEquals(List.of("synthetic result", "second result"), response.eventResults());
        assertThrows(UnsupportedOperationException.class, () -> response.eventResults().clear());
        assertTrue(new ResponseParts<>(503, List.of()).eventResults().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> new ResponseParts<>(99, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new ResponseParts<>(600, List.of()));
    }
}
