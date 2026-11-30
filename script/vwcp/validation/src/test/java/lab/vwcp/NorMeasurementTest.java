package lab.vwcp;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static lab.vwcp.WireTest.id;
import static org.junit.jupiter.api.Assertions.*;

class NorMeasurementTest {
    @TempDir Path root;

    @ParameterizedTest
    @ValueSource(ints = {5, 20, 50, 180, 220, 289, 294})
    void tornPageOrCommitNeverAppearsAsCompleteRecord(int cut) throws Exception {
        Path file = root.resolve("nor");
        byte[] raw = new byte[160], seal = new byte[64];
        try (Nor log = new Nor(file, 4)) {
            log.append(1, raw, seal, true);
            log.failAfter(cut);
            assertThrows(IOException.class, () -> log.append(2, raw, seal, true));
        }
        try (Nor recovered = new Nor(file, 4)) {
            assertEquals(List.of(1L), recovered.scan().rows().stream().map(Nor.Row::seq).toList());
            assertEquals(1, recovered.scan().isolated());
            assertEquals(0, recovered.reclaim());
            assertEquals(3, recovered.append(3, raw, seal, true).seq());
        }
    }

    @Test
    void respectsErasePolarityAndProgramPage() throws Exception {
        try (Nor log = new Nor(root.resolve("nor"), 4)) {
            log.program(128, new byte[]{0});
            assertThrows(IllegalArgumentException.class, () -> log.program(128, new byte[]{1}));
            assertThrows(IllegalArgumentException.class, () -> log.program(255, new byte[2]));
            assertArrayEquals(new byte[]{0, (byte) 0xff}, log.read(128, 2));
        }
    }

    @Test
    void retainsUnconfirmedOnFullAndIsolatesTornErase() throws Exception {
        var key = Crypto.keys("Ed25519");
        var authority = new Handoff.Issuer(id(3), 1, Crypto.keys("Ed25519"));
        var trust = new Handoff.Trust(id(3), Map.of(1, authority.key().getPublic()));
        Path file = root.resolve("nor");
        var one = Handoff.Event.seal(new Ledger.Identity(id(1), id(2), 1, 1), 0, 1, 1, new byte[3000], key);
        var two = Handoff.Event.seal(new Ledger.Identity(id(1), id(2), 1, 2), 0, 1, 1, new byte[3000], key);
        try (Nor log = new Nor(file, 4); Handoff.T1 t1 = new Handoff.T1(root.resolve("t1.db"))) {
            var first = log.append(1, one.original(), one.sealed(), false);
            assertEquals("TELEMETRY_RESERVE", assertThrows(IOException.class,
                    () -> log.append(2, two.original(), two.sealed(), false)).getMessage());
            log.append(2, two.original(), two.sealed(), true);
            assertEquals("CRITICAL_FULL", assertThrows(IOException.class,
                    () -> log.append(3, two.original(), two.sealed(), true)).getMessage());
            assertEquals(0, log.reclaim());
            assertFalse(log.confirm(first, one, authority.signed(one, id(9), 0, Handoff.State.REJECTED), trust));
            t1.submit(one, key.getPublic(), ignored -> {});
            assertTrue(log.confirm(first, one, t1.issue(one, authority, 0), trust));
            log.failAfter(250);
            assertThrows(IOException.class, log::reclaim);
        }
        try (Nor log = new Nor(file, 4)) {
            assertEquals(1, log.scan().isolated());
            assertEquals(List.of(2L), log.scan().rows().stream().map(Nor.Row::seq).toList());
            assertEquals(0, log.reclaim());
        }
    }

    @Test
    void tornReceiptRetainsBothRowsAndNoMixedSegmentReclaim() throws Exception {
        var key = Crypto.keys("Ed25519");
        var authority = new Handoff.Issuer(id(3), 1, Crypto.keys("Ed25519"));
        var trust = new Handoff.Trust(id(3), Map.of(1, authority.key().getPublic()));
        var first = Handoff.Event.seal(new Ledger.Identity(id(1), id(2), 1, 1), 0, 1, 1, new byte[512], key);
        var second = Handoff.Event.seal(new Ledger.Identity(id(1), id(2), 1, 2), 0, 1, 1, new byte[512], key);
        Path file = root.resolve("nor");
        try (Handoff.T1 t1 = new Handoff.T1(root.resolve("t1.db"))) {
            t1.submit(first, key.getPublic(), ignored -> {});
            t1.submit(second, key.getPublic(), ignored -> {});
            byte[] ack = t1.issue(first, authority, 0);
            try (Nor log = new Nor(file, 4)) {
                var row = log.append(1, first.original(), first.sealed(), true);
                log.append(2, second.original(), second.sealed(), true);
                log.failAfter(2);
                assertThrows(IOException.class, () -> log.confirm(row, first, ack, trust));
            }
            try (Nor log = new Nor(file, 4)) {
                var rows = log.scan().rows();
                assertEquals(2, rows.size());
                assertFalse(rows.get(0).confirmed());
                assertEquals(0, log.reclaim());
                assertTrue(log.confirm(rows.get(0), first, ack, trust));
                assertEquals(0, log.reclaim());
                assertTrue(log.confirm(rows.get(1), second, t1.issue(second, authority, 0), trust));
                assertEquals(1, log.reclaim());
                assertTrue(log.scan().rows().isEmpty());
                var next = Handoff.Event.seal(new Ledger.Identity(id(1), id(2), 1, 3), 0, 1, 1, new byte[512], key);
                log.append(4, new byte[3800], new byte[64], true);
                var nextRow = log.append(3, next.original(), next.sealed(), true);
                assertEquals(rows.get(0).offset(), nextRow.offset());
                assertFalse(log.confirm(rows.get(0), first, ack, trust));
                assertTrue(log.scan().rows().stream().noneMatch(Nor.Row::confirmed));
            }
        }
    }

    @Test
    void corruptedSegmentDoesNotTurnIntoAValidRecordOrPermitUnconfirmedErase() throws Exception {
        byte[] raw = new byte[]{1, 2, 3};
        try (Nor log = new Nor(root.resolve("nor"), 4)) {
            var row = log.append(1, raw, new byte[64], true);
            log.program(row.offset() + 32, new byte[]{0});
            var scan = log.scan();
            assertEquals(1, scan.isolated());
            assertEquals(0, scan.rows().size());
            assertEquals(0, log.reclaim());
        }
    }

    @Test
    void seededTornRecordsPreserveEveryEarlierCommittedPrefix() throws Exception {
        Random random = new Random(218401);
        for (int index = 0; index < 24; index++) {
            Path file = root.resolve("image-" + index);
            try (var log = new Nor(file, 4)) {
                log.append(1, new byte[128], new byte[64], true);
                log.failAfter(1 + random.nextInt(263));
                assertThrows(IOException.class, () -> log.append(2, new byte[128], new byte[64], true));
            }
            try (var reopened = new Nor(file, 4)) {
                assertEquals(List.of(1L), reopened.scan().rows().stream().map(Nor.Row::seq).toList());
            }
        }
    }

    @Test
    void unknownSegmentVersionPreservesBytesAndIsolates() throws Exception {
        try (Nor log = new Nor(root.resolve("nor"), 4)) {
            log.append(1, new byte[128], new byte[64], true);
            log.program(2 * Nor.SECTOR + 4, new byte[]{0});
            byte[] old = log.read(2 * Nor.SECTOR, Nor.SECTOR);
            assertEquals(1, log.scan().isolated());
            assertEquals(0, log.reclaim());
            assertArrayEquals(old, log.read(2 * Nor.SECTOR, Nor.SECTOR));
        }
    }

    @Test
    void backpressureHysteresisDoesNotDegradeUnknownOrCritical() {
        var policy = new Nor.Pressure();
        assertTrue(policy.admit(Nor.Category.TELEMETRY, 79));
        assertFalse(policy.admit(Nor.Category.TELEMETRY, 80));
        assertTrue(policy.alarm());
        assertFalse(policy.admit(Nor.Category.TELEMETRY, 61));
        assertTrue(policy.admit(Nor.Category.UNKNOWN, 99));
        assertTrue(policy.admit(Nor.Category.CRITICAL, 99));
        assertTrue(policy.admit(Nor.Category.TELEMETRY, 60));
        assertFalse(policy.alarm());
    }

    @Test
    void replayOfACompleteOldImageCannotRestoreARecordMissingFromTheBackup() throws Exception {
        Path data = Files.createDirectory(root.resolve("data"));
        Path anchor = root.resolve("independent");
        Path image = data.resolve("nor");
        Ledger.provision(data, anchor, 7, 0);
        try (Nor first = new Nor(image, 4)) {
            first.append(new Ledger(data, anchor, 1).allocate(), new byte[]{1}, new byte[64], true);
        }
        byte[] oldA = Files.readAllBytes(data.resolve("a")), oldB = Files.readAllBytes(data.resolve("b"));
        byte[] oldImage = Files.readAllBytes(image);
        try (Nor second = new Nor(image, 4)) {
            second.append(new Ledger(data, anchor, 1).allocate(), new byte[]{2}, new byte[64], true);
        }
        Files.write(data.resolve("a"), oldA);
        Files.write(data.resolve("b"), oldB);
        Files.write(image, oldImage);
        assertThrows(IOException.class, () -> new Ledger(data, anchor, 1));
        try (Nor recovered = new Nor(image, 4)) {
            assertEquals(List.of(1L), recovered.scan().rows().stream().map(Nor.Row::seq).toList());
            assertEquals(0, recovered.reclaim());
        }
    }

    @Test
    void weighingKeepsSignedGramsExactMagnitudeAndInvalidStates() {
        var valid = Measurement.Quality.VALID;
        var maximum = new Measurement.Reading(Integer.MAX_VALUE, valid, "adc:up:1");
        var minimum = new Measurement.Reading(Integer.MIN_VALUE, valid, "adc:down:1");
        var zero = new Measurement.Reading(0, valid, "adc:down:1");
        var missing = new Measurement.Reading(null, Measurement.Quality.MISSING, "adc:down:1");
        assertEquals(4294967295L, Measurement.net(maximum, minimum).grams());
        assertEquals(Measurement.Quality.OVERFLOW, Measurement.net(maximum, minimum).quality());
        assertEquals("0.000", Measurement.net(zero, zero).kilograms().toPlainString());
        assertEquals(Measurement.Quality.NEGATIVE, Measurement.net(minimum, zero).quality());
        assertEquals("-2147483.648", Measurement.net(minimum, zero).kilograms().toPlainString());
        assertEquals(Measurement.Quality.MISSING, Measurement.net(maximum, missing).quality());
        for (var quality : List.of(Measurement.Quality.INVALID, Measurement.Quality.RANGE)) {
            assertEquals(quality, Measurement.net(new Measurement.Reading(1, quality, "raw"), zero).quality());
        }
        byte[] grams = Wire.le(new byte[4]).putInt(Integer.MIN_VALUE).array();
        assertArrayEquals(new byte[]{0, 0, 0, (byte) 0x80}, grams);
        assertEquals(Integer.MIN_VALUE, Wire.le(grams).getInt());
    }

    @Test
    void stableDualItemKeysAndAllSingleModes() {
        var parent = new Ledger.Identity(id(1), id(2), 7, 1);
        for (var mode : Measurement.Mode.values()) {
            String left = Measurement.item(parent, mode, 1);
            assertEquals(left, Measurement.item(parent, mode, 1));
            if (mode != Measurement.Mode.DUAL_240) {
                assertThrows(IllegalArgumentException.class, () -> Measurement.item(parent, mode, 2));
            } else {
                String right = Measurement.item(parent, mode, 2);
                assertNotEquals(left, right);
                assertFalse(List.of(left, right).contains(parent.key()));
            }
        }
    }

    @Test
    void syntheticWorkPreservesPhaseChannelsAdcCalibrationTimestampAndUid() {
        var parent = new Ledger.Identity(id(1), id(2), 8, 1);
        var gross = new Measurement.Reading(3700, Measurement.Quality.VALID, "ADC:rise:66");
        var tare = new Measurement.Reading(1100, Measurement.Quality.VALID, "ADC:fall:81");
        var left = new Measurement.Item(1, Measurement.Channel.CH1_TOOTH_LEFT, gross, tare);
        var right = new Measurement.Item(2, Measurement.Channel.CH2_TOOTH_RIGHT, gross, tare);
        var uid = new Measurement.Observation(1, 42, true, false, List.of("00aabbcc00000001"));
        var work = new Measurement.Work(parent, Measurement.Mode.DUAL_240, 127, 2, 11,
                List.of(left, right), List.of(uid));
        assertEquals(127, work.utcMillis());
        assertEquals(2, work.timeQuality());
        assertEquals(11, work.calibration());
        assertEquals("ADC:rise:66", work.items().get(0).risingGross().adcReference());
        assertEquals("ADC:fall:81", work.items().get(1).fallingTare().adcReference());
        assertEquals(2600, work.items().get(0).net().grams());
        assertEquals(List.of(uid), work.rfid());
        assertThrows(IllegalArgumentException.class, () -> new Measurement.Work(parent, Measurement.Mode.DUAL_240,
                -1, 0, 1, List.of(left, left), List.of()));
        for (var channel : List.of(Measurement.Channel.CH3_ARM_LEFT, Measurement.Channel.CH4_ARM_RIGHT)) {
            for (var mode : List.of(Measurement.Mode.ARM_600, Measurement.Mode.ARM_660)) {
                assertEquals(channel, new Measurement.Work(parent, mode, -1, 0, 1,
                        List.of(new Measurement.Item(1, channel, gross, tare)), List.of()).items().get(0).channel());
            }
        }
    }

    @Test
    void rfidWindowFailuresAndLeftRightAmbiguityPreserveAllEvidence() {
        String left = "0011223344556677", right = "10000000000000ff";
        var good = new Measurement.Observation(1, 8, true, false, List.of(left, left));
        assertFalse(Measurement.review(8, List.of(good)).reviewRequired());
        assertEquals(0, java.util.HexFormat.of().parseHex(good.rawUids().get(0))[0]);
        for (var bad : List.of(
                new Measurement.Observation(1, 7, true, false, List.of(right)),
                new Measurement.Observation(1, 8, false, false, List.of(right)),
                new Measurement.Observation(1, 8, true, true, List.of(right)),
                new Measurement.Observation(1, 8, true, false, List.of()),
                new Measurement.Observation(2, 8, true, false, List.of(left, right)),
                new Measurement.Observation(2, 8, true, false, List.of(left)))) {
            var result = Measurement.review(8, List.of(good, bad));
            assertTrue(result.reviewRequired());
            assertEquals(List.of(good, bad), result.evidence());
        }
    }
}
