package cn.iocoder.yudao.module.sanitation.gis.service.geofence;

import cn.iocoder.yudao.module.sanitation.gis.controller.admin.vo.ExecutionReviewVO.*;
import cn.iocoder.yudao.module.sanitation.gis.service.geofence.ExecutionReviewRules.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExecutionReviewRulesTest {
    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 0, 0);
    private static final LocalDateTime FROM = T;
    private static final LocalDateTime TO = T.plusMinutes(10);
    private static final GeofenceGeometry.Polygon POLYGON = GeofenceGeometry.polygon(List.of(
            GeofenceGeometry.coordinate("100.0000000", "20.0000000"),
            GeofenceGeometry.coordinate("100.0100000", "20.0000000"),
            GeofenceGeometry.coordinate("100.0100000", "20.0100000"),
            GeofenceGeometry.coordinate("100.0000000", "20.0100000")));

    @Test
    void enterAndExitCandidatesRequireTwoDistinctTimesOnBothSides() {
        Calculation enter = calculate(samples(
                sample(1, T, "100.0200000", "20.0050000", "5") ,
                sample(2, T.plusMinutes(1), "100.0200000", "20.0050000", "5"),
                sample(3, T.plusMinutes(2), "100.0050000", "20.0050000", "5"),
                sample(4, T.plusMinutes(3), "100.0050000", "20.0050000", "5")));
        assertEquals(1, enter.candidates().size());
        assertEquals("ENTER_CANDIDATE", enter.candidates().get(0).type());
        assertEquals("O1", enter.candidates().get(0).beforeSupport().get(0));
        assertEquals("O4", enter.candidates().get(0).afterSupport().get(1));
        assertEquals("T+1m", relative(enter.candidates().get(0).from()));
        assertEquals("T+2m", relative(enter.candidates().get(0).to()));
        assertEquals(2, enter.runs().size());
        assertEquals(2, enter.summary().insideCount());
        assertEquals(2, enter.summary().outsideCount());

        Calculation exit = calculate(samples(
                sample(10, T, "100.0050000", "20.0050000", "5"),
                sample(11, T.plusMinutes(1), "100.0050000", "20.0050000", "5"),
                sample(12, T.plusMinutes(2), "100.0200000", "20.0050000", "5"),
                sample(13, T.plusMinutes(3), "100.0200000", "20.0050000", "5")));
        assertEquals(1, exit.candidates().size());
        assertEquals("EXIT_CANDIDATE", exit.candidates().get(0).type());
        assertEquals(1, exit.summary().exitCandidateCount());
    }

    @Test
    void singlePointRunsAndBoundaryAreNeverCandidates() {
        Calculation shortRun = calculate(samples(
                sample(1, T, "100.0200000", "20.0050000", "5"),
                sample(2, T.plusMinutes(1), "100.0200000", "20.0050000", "5"),
                sample(3, T.plusMinutes(2), "100.0050000", "20.0050000", "5"),
                sample(4, T.plusMinutes(3), "100.0200000", "20.0050000", "5"),
                sample(5, T.plusMinutes(4), "100.0200000", "20.0050000", "5")));
        assertEquals(0, shortRun.candidates().size());
        assertTrue(shortRun.runs().stream().anyMatch(run -> run.sampleTimes() == 1));

        Calculation boundary = calculate(samples(
                sample(1, T, "100.0200000", "20.0050000", "5"),
                sample(2, T.plusMinutes(1), "100.0200000", "20.0050000", "5"),
                sample(3, T.plusMinutes(2), "100.0000000", "20.0050000", "5"),
                sample(4, T.plusMinutes(3), "100.0050000", "20.0050000", "5"),
                sample(5, T.plusMinutes(4), "100.0050000", "20.0050000", "5")));
        assertEquals(0, boundary.candidates().size());
        assertTrue(boundary.breaks().stream().anyMatch(br -> br.reasonCodes().contains("BOUNDARY_OBSERVATION")));
        assertEquals(1, boundary.summary().boundaryCount());
    }

    @Test
    void sampleGapIsExclusiveAtOneHundredEightyThousandMilliseconds() {
        Calculation atBoundary = calculate(samples(
                sample(1, T, "100.0200000", "20.0050000", "5"),
                sample(2, T.plusMinutes(1), "100.0200000", "20.0050000", "5"),
                sample(3, T.plusMinutes(4), "100.0050000", "20.0050000", "5"),
                sample(4, T.plusMinutes(5), "100.0050000", "20.0050000", "5")));
        assertEquals(1, atBoundary.candidates().size());

        Calculation overBoundary = calculate(samples(
                sample(1, T, "100.0200000", "20.0050000", "5"),
                sample(2, T.plusMinutes(1), "100.0200000", "20.0050000", "5"),
                sample(3, T.plusMinutes(4).plusNanos(1_000_000), "100.0050000", "20.0050000", "5"),
                sample(4, T.plusMinutes(5), "100.0050000", "20.0050000", "5")));
        assertEquals(0, overBoundary.candidates().size());
        assertTrue(overBoundary.breaks().stream().anyMatch(br -> br.reasonCodes().contains("SAMPLE_GAP")));
    }

    @Test
    void versionHistoryAndSourceChangesBreakContinuity() {
        VersionInput v1 = version(1, 1, T.minusHours(1), T.plusMinutes(2), "WGS84", "ENABLED");
        VersionInput v2 = version(2, 2, T.plusMinutes(2), null, "WGS84", "ENABLED");
        Calculation switched = calculateWithVersions(samples(
                sample(1, T, "100.0200000", "20.0050000", "5"),
                sample(2, T.plusMinutes(1), "100.0200000", "20.0050000", "5"),
                sample(3, T.plusMinutes(2), "100.0050000", "20.0050000", "5"),
                sample(4, T.plusMinutes(3), "100.0050000", "20.0050000", "5")), List.of(v1, v2));
        assertEquals(0, switched.candidates().size());
        assertTrue(switched.breaks().stream().anyMatch(br -> br.reasonCodes().contains("AREA_VERSION_CHANGED")));

        VersionInput historyVersion = version(1, 1, T.minusHours(1), null, "WGS84", "ENABLED");
        Calculation historyChanged = calculateWithVersions(samples(
                sampleWithHistory(1, T, 701),
                sampleWithHistory(2, T.plusMinutes(1), 701),
                sampleWithHistory(3, T.plusMinutes(2), 702),
                sampleWithHistory(4, T.plusMinutes(3), 702)), List.of(historyVersion), List.of(
                new HistoryInput(701, T.minusHours(1), T.plusMinutes(2)),
                new HistoryInput(702, T.plusMinutes(2), null)));
        assertEquals(0, historyChanged.candidates().size());
        assertTrue(historyChanged.breaks().stream().anyMatch(br -> br.reasonCodes().contains("HISTORY_CHANGED")));
    }

    @Test
    void equivalentDuplicateSourcesCountOnceAndConflictsAreUnknown() {
        Calculation equivalent = calculate(samples(
                sample(1, T, "100.0200000", "20.0050000", "5"),
                sample(2, T, "100.0200000", "20.0050000", "5"),
                sample(3, T.plusMinutes(1), "100.0050000", "20.0050000", "5"),
                sample(4, T.plusMinutes(2), "100.0050000", "20.0050000", "5")));
        assertEquals(4, equivalent.summary().pointCount());
        assertEquals(3, equivalent.summary().observationCount());
        assertEquals(2, equivalent.observations().get(0).sampleCount());
        assertEquals(2, equivalent.observations().get(0).sources().size());
        assertEquals(0, equivalent.candidates().size());

        Calculation conflict = calculate(samples(
                sample(1, T, "100.0200000", "20.0050000", "5"),
                sample(2, T, "100.0050000", "20.0050000", "5"),
                sample(3, T.plusMinutes(1), "100.0050000", "20.0050000", "5")));
        assertEquals("UNKNOWN", conflict.observations().get(0).relation());
        assertEquals("SIMULTANEOUS_CONFLICT", conflict.observations().get(0).reasonCode());
        assertEquals(2, conflict.observations().get(0).sources().size());
        assertTrue(conflict.observations().get(0).sources().stream()
                .map(Source::longitude).filter(value -> value != null && !value.isBlank()).count() == 2);
    }

    @Test
    void diagnosticsAreHardBarriersAndDoNotBecomeFormalSources() {
        Calculation result = calculateWithRejections(samples(
                sample(1, T, "100.0200000", "20.0050000", "5"),
                sample(2, T.plusMinutes(1), "100.0200000", "20.0050000", "5"),
                sample(3, T.plusMinutes(2), "100.0050000", "20.0050000", "5"),
                sample(4, T.plusMinutes(3), "100.0050000", "20.0050000", "5")),
                List.of(new ExecutionReviewRules.RejectionInput(T.plusSeconds(90), "INVALID_FIX")));
        assertEquals(0, result.candidates().size());
        assertEquals(1, result.diagnostics().size());
        assertEquals(1, result.summary().diagnosticCount());
        assertTrue(result.breaks().stream().anyMatch(br -> br.reasonCodes().contains("REJECTED_DIAGNOSTIC")));

        Calculation noTrustedTime = calculateWithRejections(samples(
                sample(1, T, "100.0200000", "20.0050000", "5")),
                List.of(new ExecutionReviewRules.RejectionInput(null, "INVALID_TIME")));
        assertEquals(0, noTrustedTime.diagnostics().size());
        assertEquals(1, noTrustedTime.summary().pointCount());
    }

    @Test
    void qualityCrsHistoryAndBoundaryReasonsFollowTheApprovedPriority() {
        VersionInput disabled = version(1, 1, T.minusHours(1), null, "WGS84", "DISABLED");
        VersionInput cgcs = version(1, 1, T.minusHours(1), null, "CGCS2000", "ENABLED");
        Calculation disabledResult = calculateWithVersions(samples(
                sample(1, T, "100.0200000", "20.0050000", "0")), List.of(disabled));
        assertEquals("AREA_DISABLED", disabledResult.observations().get(0).reasonCode());
        Calculation mismatch = calculateWithVersions(samples(
                sample(1, T, "100.0200000", "20.0050000", "5")), List.of(cgcs));
        assertEquals("CRS_MISMATCH", mismatch.observations().get(0).reasonCode());
        Calculation insufficient = calculateWithVersions(samples(
                sample(1, T, "100.0200000", "20.0050000", "101")), List.of(
                version(1, 1, T.minusHours(1), null, "WGS84", "ENABLED")));
        assertEquals("INSUFFICIENT_ACCURACY", insufficient.observations().get(0).reasonCode());

        Calculation unresolved = calculateWithVersions(samples(new ExecutionReviewRules.SampleInput(
                99, 999, 0, 1, 2, 3, 4, 0, T, T,
                new BigDecimal("100.0200000"), new BigDecimal("20.0050000"), new BigDecimal("5"))),
                List.of(version(1, 1, T.minusHours(1), null, "WGS84", "ENABLED")));
        assertEquals("HISTORY_UNRESOLVED", unresolved.observations().get(0).reasonCode());
        assertTrue(unresolved.observations().get(0).sources().isEmpty());
        assertNull(unresolved.observations().get(0).historyId());
    }

    @Test
    void emptyGapsAndVersionCoverageAreExplicitWithoutInventingSamples() {
        Calculation noSamples = calculateWithVersions(List.of(), List.of(version(1, 1, T.minusHours(1), null,
                "WGS84", "ENABLED")));
        assertEquals(0, noSamples.summary().pointCount());
        assertEquals(0, noSamples.summary().observationCount());
        assertTrue(noSamples.breaks().stream().anyMatch(br -> br.reasonCodes().contains("NO_SAMPLE")));

        Calculation noVersion = calculateWithVersions(List.of(), List.of());
        assertTrue(noVersion.breaks().stream().anyMatch(br -> br.reasonCodes().contains("AREA_VERSION_NOT_EFFECTIVE")));

        Calculation gap = calculateWithVersions(List.of(), List.of(version(1, 1, T.minusHours(1), null,
                "WGS84", "ENABLED")), List.of(new HistoryInput(701, T, T.plusMinutes(5))));
        assertTrue(gap.breaks().stream().anyMatch(br -> br.reasonCodes().contains("NO_AUTHORIZED_HISTORY")));
        assertThrows(IllegalStateException.class, () -> calculateWithVersions(samples(
                sample(1, T.plusMinutes(6), "100.0200000", "20.0050000", "5")),
                List.of(version(1, 1, T.minusHours(1), null, "WGS84", "ENABLED")),
                List.of(new HistoryInput(701, T, T.plusMinutes(5)))));
    }

    @Test
    void sourceEventIdsRemainStringsAndUseNumericLongOrder() {
        Calculation result = calculate(samples(
                new ExecutionReviewRules.SampleInput(9007199254740994L, 701, 0, 1, 2, 3, 4, 0,
                        T, T, new BigDecimal("100.0200000"), new BigDecimal("20.0050000"), new BigDecimal("5")),
                new ExecutionReviewRules.SampleInput(9007199254740993L, 701, 0, 1, 2, 3, 4, 0,
                        T.plusMinutes(1), T.plusMinutes(1), new BigDecimal("100.0050000"),
                        new BigDecimal("20.0050000"), new BigDecimal("5"))));
        assertEquals("9007199254740994", result.observations().get(0).sources().get(0).eventId());
        assertEquals("9007199254740993", result.observations().get(1).sources().get(0).eventId());
        assertTrue(result.observations().get(0).capturedAt().endsWith(".000Z"));
    }

    private static Calculation calculate(List<ExecutionReviewRules.SampleInput> samples) {
        return calculateWithVersions(samples, List.of(version(1, 1, T.minusHours(1), null, "WGS84", "ENABLED")));
    }

    private static Calculation calculateWithVersions(List<ExecutionReviewRules.SampleInput> samples,
                                                     List<ExecutionReviewRules.VersionInput> versions) {
        return calculateWithVersions(samples, versions, List.of(new HistoryInput(701, T.minusHours(1), null)));
    }

    private static Calculation calculateWithVersions(List<ExecutionReviewRules.SampleInput> samples,
                                                     List<ExecutionReviewRules.VersionInput> versions,
                                                     List<HistoryInput> histories) {
        return ExecutionReviewRules.calculate(FROM, TO, histories, versions, samples, List.of());
    }

    private static Calculation calculateWithRejections(List<ExecutionReviewRules.SampleInput> samples,
                                                       List<ExecutionReviewRules.RejectionInput> rejections) {
        return ExecutionReviewRules.calculate(FROM, TO,
                List.of(new HistoryInput(701, T.minusHours(1), null)),
                List.of(version(1, 1, T.minusHours(1), null, "WGS84", "ENABLED")), samples, rejections);
    }

    private static List<ExecutionReviewRules.SampleInput> samples(ExecutionReviewRules.SampleInput... values) {
        return List.of(values);
    }

    private static ExecutionReviewRules.SampleInput sample(long event, LocalDateTime at,
                                                           String longitude, String latitude,
                                                           String accuracy) {
        return new ExecutionReviewRules.SampleInput(event, 701, 0, 901, 902, 903, 904, 0,
                at, at, new BigDecimal(longitude), new BigDecimal(latitude), new BigDecimal(accuracy));
    }

    private static ExecutionReviewRules.SampleInput sampleWithHistory(long event, LocalDateTime at,
                                                                       long historyId) {
        return new ExecutionReviewRules.SampleInput(event, historyId, 0, 901, 902, 903, 904, 0,
                at, at, new BigDecimal("100.0200000"), new BigDecimal("20.0050000"), new BigDecimal("5"));
    }

    private static VersionInput version(long id, int version, LocalDateTime from, LocalDateTime to,
                                        String crs, String status) {
        return new VersionInput(id, version, "区域 " + id,
                GeofenceRules.AreaStatus.valueOf(status), GeofenceRules.CoordinateSystem.valueOf(crs),
                POLYGON, "FIELD_SURVEY", "项目资料", from, to);
    }

    private static String relative(String value) {
        LocalDateTime parsed = GeofenceRules.parseUtc(value);
        long minutes = java.time.Duration.between(T, parsed).toMinutes();
        return "T+" + minutes + "m";
    }
}
