package cn.iocoder.yudao.module.sanitation.gis.service.geofence;

import cn.iocoder.yudao.module.sanitation.gis.controller.admin.vo.ExecutionReviewVO;
import cn.iocoder.yudao.module.sanitation.gis.controller.admin.vo.ExecutionReviewVO.*;
import cn.iocoder.yudao.module.sanitation.gis.service.TrackPointRules;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Pure deterministic evaluation of an already authorized, bounded execution window. */
public final class ExecutionReviewRules {
    public static final String RULE_VERSION = "G27-NOMINAL-CONTINUITY-V1";
    public static final String INTERPRETATION = "NOMINAL_OBSERVATIONS_ONLY";
    public static final int MAX_HOURS = 24;
    public static final int MAX_POINTS = 5000;
    public static final int MAX_REJECTED = 5000;
    public static final int MAX_GAP_MILLIS = 180000;
    public static final int MIN_SAMPLES_PER_SIDE = 2;
    public static final int MAX_HISTORY_WINDOWS = 128;
    public static final int MAX_AREA_VERSIONS = 128;

    private static final String UNKNOWN = "UNKNOWN";
    private static final String INSIDE = "INSIDE";
    private static final String OUTSIDE = "OUTSIDE";
    private static final String BOUNDARY = "BOUNDARY";
    private static final String REPORTED_ACCURACY = "REPORTED_ACCURACY";
    private static final String UNQUALIFIED = "UNQUALIFIED";

    private static final String NO_AUTHORIZED_HISTORY = "NO_AUTHORIZED_HISTORY";
    private static final String NO_SAMPLE = "NO_SAMPLE";
    private static final String LEADING_UNOBSERVED = "LEADING_UNOBSERVED";
    private static final String TRAILING_UNOBSERVED = "TRAILING_UNOBSERVED";
    private static final String HISTORY_CHANGED = "HISTORY_CHANGED";
    private static final String AREA_VERSION_CHANGED = "AREA_VERSION_CHANGED";
    private static final String AREA_VERSION_NOT_EFFECTIVE = "AREA_VERSION_NOT_EFFECTIVE";
    private static final String AREA_DISABLED = "AREA_DISABLED";
    private static final String CRS_MISMATCH = "CRS_MISMATCH";
    private static final String INVALID_SOURCE_POINT = "INVALID_SOURCE_POINT";
    private static final String INSUFFICIENT_ACCURACY = "INSUFFICIENT_ACCURACY";
    private static final String UNSUPPORTED_CRS = "UNSUPPORTED_CRS";
    private static final String HISTORY_UNRESOLVED = "HISTORY_UNRESOLVED";
    private static final String SIMULTANEOUS_CONFLICT = "SIMULTANEOUS_CONFLICT";
    private static final String REJECTED_DIAGNOSTIC = "REJECTED_DIAGNOSTIC";
    private static final String BOUNDARY_OBSERVATION = "BOUNDARY_OBSERVATION";
    private static final String SOURCE_CHANGED = "SOURCE_CHANGED";
    private static final String SAMPLE_GAP = "SAMPLE_GAP";

    private static final List<String> BREAK_ORDER = List.of(
            NO_AUTHORIZED_HISTORY, NO_SAMPLE, LEADING_UNOBSERVED, TRAILING_UNOBSERVED,
            HISTORY_CHANGED, AREA_VERSION_CHANGED, AREA_VERSION_NOT_EFFECTIVE, AREA_DISABLED,
            CRS_MISMATCH, INVALID_SOURCE_POINT, INSUFFICIENT_ACCURACY, UNSUPPORTED_CRS,
            HISTORY_UNRESOLVED, SIMULTANEOUS_CONFLICT, REJECTED_DIAGNOSTIC,
            BOUNDARY_OBSERVATION, SOURCE_CHANGED, SAMPLE_GAP);
    private static final Map<String, Integer> REASON_RANK = indexBreakOrder();
    private static final List<String> OBSERVATION_PRIORITY = List.of(
            HISTORY_UNRESOLVED, AREA_VERSION_NOT_EFFECTIVE, AREA_DISABLED, INVALID_SOURCE_POINT,
            UNSUPPORTED_CRS, CRS_MISMATCH, INSUFFICIENT_ACCURACY, REJECTED_DIAGNOSTIC,
            SIMULTANEOUS_CONFLICT);
    private static final Map<String, Integer> OBSERVATION_RANK = indexObservationPriority();
    private static final Set<String> TRUSTED_REJECTIONS = Set.of(
            "INVALID_COORDINATE", "UNSUPPORTED_COORDINATE_SYSTEM", "INVALID_FIX",
            "INVALID_QUALITY", "UNRESOLVED_HISTORY", "SCOPE_MISMATCH");

    private ExecutionReviewRules() {}

    public record HistoryInput(long historyId, LocalDateTime validFrom, LocalDateTime validTo) {}

    public record VersionInput(long versionId, int version, String areaName,
                               GeofenceRules.AreaStatus areaStatus,
                               GeofenceRules.CoordinateSystem coordinateSystem,
                               GeofenceGeometry.Polygon polygon, String sourceProvider,
                               String sourceReference, LocalDateTime effectiveFrom,
                               LocalDateTime effectiveTo) {}

    public record SampleInput(long eventId, long historyId, int sourceKind, long deviceId,
                              long installationId, long terminalId, long sourceGrantId,
                              int coordinateSystem, LocalDateTime capturedAt,
                              LocalDateTime receivedAt, BigDecimal longitude,
                              BigDecimal latitude, BigDecimal accuracyM) {}

    public record RejectionInput(LocalDateTime capturedAt, String reasonCode) {}

    public record Calculation(List<History> histories, List<AreaVersion> versions,
                              List<Observation> observations, List<Diagnostic> diagnostics,
                              List<Run> runs, List<Candidate> candidates, List<Break> breaks,
                              Summary summary) {
        public Calculation {
            histories = List.copyOf(histories);
            versions = List.copyOf(versions);
            observations = List.copyOf(observations);
            diagnostics = List.copyOf(diagnostics);
            runs = List.copyOf(runs);
            candidates = List.copyOf(candidates);
            breaks = List.copyOf(breaks);
        }
    }

    public static HistoryWindowLimits limits() {
        return new HistoryWindowLimits(MAX_HOURS, MAX_POINTS, MAX_REJECTED,
                MAX_GAP_MILLIS / 1000, MIN_SAMPLES_PER_SIDE,
                MAX_HISTORY_WINDOWS, MAX_AREA_VERSIONS);
    }

    public record HistoryWindowLimits(int maxHours, int maxPoints, int maxRejected,
                                      int maxGapSeconds, int minSamplesPerSide,
                                      int maxHistoryWindows, int maxAreaVersions) {}

    public static Calculation calculate(LocalDateTime from, LocalDateTime to,
                                        List<HistoryInput> histories,
                                        List<VersionInput> versions,
                                        List<SampleInput> samples,
                                        List<RejectionInput> rejections) {
        requireWindow(from, to);
        List<H> preparedHistories = prepareHistories(from, to, histories);
        List<V> preparedVersions = prepareVersions(from, to, versions);
        List<P> preparedSamples = prepareSamples(from, to, samples);
        Map<LocalDateTime, Integer> diagnostics = diagnosticCounts(from, to, preparedHistories, rejections);

        List<Obs> observations = observations(from, to, preparedHistories, preparedVersions,
                preparedSamples, diagnostics);
        List<Boolean> connected = new ArrayList<>();
        Map<BreakKey, LinkedHashSet<String>> breakMap = new LinkedHashMap<>();
        addStaticBreaks(from, to, preparedHistories, preparedVersions, observations, breakMap);
        addPointBreaks(observations, diagnostics, breakMap);
        addEdgesAndBreaks(observations, preparedHistories, diagnostics, connected, breakMap);

        List<Run> runs = makeRuns(observations, connected);
        List<Candidate> candidates = makeCandidates(observations, runs, connected);
        List<Break> breaks = finalizeBreaks(breakMap);
        Summary summary = summary(preparedSamples, observations, diagnostics, candidates);
        return new Calculation(
                preparedHistories.stream().map(H::view).toList(),
                preparedVersions.stream().map(V::view).toList(),
                observations.stream().map(Obs::view).toList(),
                diagnosticViews(diagnostics), runs, candidates, breaks, summary);
    }

    private static void requireWindow(LocalDateTime from, LocalDateTime to) {
        if (from == null || to == null || !from.isBefore(to)
                || Duration.between(from, to).compareTo(Duration.ofHours(MAX_HOURS)) > 0
                || !millis(from) || !millis(to)) {
            throw new IllegalArgumentException("G27 invalid execution review window");
        }
    }

    private static List<H> prepareHistories(LocalDateTime from, LocalDateTime to,
                                            List<HistoryInput> input) {
        if (input == null) throw integrity();
        Map<Long, H> ids = new HashMap<>();
        for (HistoryInput row : input) {
            if (row == null || row.historyId() <= 0 || row.validFrom() == null
                    || row.validTo() != null && !row.validFrom().isBefore(row.validTo())
                    || !millis(row.validFrom()) || row.validTo() != null && !millis(row.validTo())) {
                throw integrity();
            }
            if (!row.validFrom().isBefore(to) || row.validTo() != null && !row.validTo().isAfter(from)) {
                continue;
            }
            LocalDateTime clippedFrom = row.validFrom().isBefore(from) ? from : row.validFrom();
            LocalDateTime clippedTo = row.validTo() != null && row.validTo().isBefore(to) ? row.validTo() : to;
            H value = new H(row.historyId(), row.validFrom(), row.validTo(), clippedFrom, clippedTo);
            if (ids.putIfAbsent(row.historyId(), value) != null) throw integrity();
        }
        List<H> result = ids.values().stream()
                .sorted(Comparator.comparing(H::clippedFrom).thenComparingLong(H::historyId)).toList();
        if (result.isEmpty()) throw integrity();
        for (int i = 1; i < result.size(); i++) {
            if (result.get(i).clippedFrom().isBefore(result.get(i - 1).clippedTo())) throw integrity();
        }
        return result;
    }

    private static List<V> prepareVersions(LocalDateTime from, LocalDateTime to,
                                            List<VersionInput> input) {
        if (input == null) throw integrity();
        Set<Long> ids = new HashSet<>();
        Set<Integer> versions = new HashSet<>();
        List<V> result = new ArrayList<>();
        for (VersionInput row : input) {
            if (row == null || row.versionId() <= 0 || row.version() < 1 || row.areaName() == null
                    || row.areaStatus() == null || row.coordinateSystem() == null || row.polygon() == null
                    || row.sourceProvider() == null || row.sourceReference() == null
                    || row.effectiveFrom() == null || row.effectiveTo() != null
                    && !row.effectiveFrom().isBefore(row.effectiveTo())
                    || !millis(row.effectiveFrom())
                    || row.effectiveTo() != null && !millis(row.effectiveTo())
                    || !ids.add(row.versionId()) || !versions.add(row.version())) throw integrity();
            if (!row.effectiveFrom().isBefore(to)
                    || row.effectiveTo() != null && !row.effectiveTo().isAfter(from)) continue;
            result.add(new V(row));
        }
        result.sort(Comparator.comparing((V value) -> value.effectiveFrom()).thenComparingInt(V::version));
        for (int i = 1; i < result.size(); i++) {
            V previous = result.get(i - 1);
            V current = result.get(i);
            if (!previous.effectiveFrom().isBefore(current.effectiveFrom())
                    || previous.effectiveTo() == null
                    || !previous.effectiveTo().equals(current.effectiveFrom())) throw integrity();
        }
        return List.copyOf(result);
    }

    private static List<P> prepareSamples(LocalDateTime from, LocalDateTime to, List<SampleInput> input) {
        if (input == null) throw integrity();
        Set<Long> eventIds = new HashSet<>();
        List<P> result = new ArrayList<>(input.size());
        for (SampleInput row : input) {
            if (row == null || row.eventId() <= 0 || row.historyId() <= 0
                    || row.sourceKind() < 0 || row.sourceKind() > 2
                    || row.deviceId() <= 0 || row.installationId() <= 0 || row.terminalId() <= 0
                    || row.sourceGrantId() <= 0 || row.capturedAt() == null || row.receivedAt() == null
                    || !row.capturedAt().isBefore(to) || row.capturedAt().isBefore(from)
                    || row.capturedAt().isAfter(row.receivedAt())
                    || !millis(row.capturedAt()) || !millis(row.receivedAt())
                    || !eventIds.add(row.eventId())) throw integrity();
            result.add(new P(row));
        }
        result.sort(Comparator.comparing((P value) -> value.input().capturedAt())
                .thenComparingLong(value -> value.input().eventId()));
        return List.copyOf(result);
    }

    private static Map<LocalDateTime, Integer> diagnosticCounts(
            LocalDateTime from, LocalDateTime to, List<H> histories, List<RejectionInput> input) {
        if (input == null) throw integrity();
        Map<LocalDateTime, Integer> result = new LinkedHashMap<>();
        for (RejectionInput row : input) {
            if (row == null || row.capturedAt() == null || !millis(row.capturedAt())
                    || row.capturedAt().isBefore(from) || !row.capturedAt().isBefore(to)) {
                continue;
            }
            if (!TRUSTED_REJECTIONS.contains(row.reasonCode())) continue;
            if (historyAt(histories, row.capturedAt()) == null) continue;
            result.merge(row.capturedAt(), 1, Integer::sum);
        }
        return result;
    }

    private static List<Obs> observations(LocalDateTime from, LocalDateTime to,
                                          List<H> histories, List<V> versions,
                                          List<P> samples, Map<LocalDateTime, Integer> diagnostics) {
        List<Obs> result = new ArrayList<>();
        int cursor = 0;
        int observationNumber = 0;
        while (cursor < samples.size()) {
            LocalDateTime at = samples.get(cursor).input().capturedAt();
            int end = cursor + 1;
            while (end < samples.size() && samples.get(end).input().capturedAt().equals(at)) end++;
            List<P> group = List.copyOf(samples.subList(cursor, end));
            H history = historyAt(histories, at);
            if (history == null) throw integrity();
            V version = versionAt(versions, at);
            List<PointAssessment> assessments = new ArrayList<>(group.size());
            for (P point : group) assessments.add(assessPoint(point, history, version, to));

            String groupReason = null;
            for (PointAssessment assessment : assessments) {
                if (assessment.reason() != null
                        && (groupReason == null
                        || observationRank(assessment.reason()) < observationRank(groupReason))) {
                    groupReason = assessment.reason();
                }
            }
            if (groupReason == null && diagnostics.containsKey(at)) groupReason = REJECTED_DIAGNOSTIC;
            if (groupReason == null && group.size() > 1 && !equivalent(assessments)) {
                groupReason = SIMULTANEOUS_CONFLICT;
            }
            boolean unresolved = assessments.stream()
                    .anyMatch(value -> HISTORY_UNRESOLVED.equals(value.reason()));
            String relation = groupReason == null
                    ? assessments.get(0).relation().name() : UNKNOWN;
            String quality = UNKNOWN.equals(relation) ? UNQUALIFIED : REPORTED_ACCURACY;
            List<Source> sources = unresolved ? List.of() : assessments.stream()
                    .map(PointAssessment::source).toList();
            observationNumber++;
            result.add(new Obs("O" + observationNumber, at,
                    unresolved ? null : Long.valueOf(history.historyId()),
                    unresolved ? null : version == null ? null : Long.valueOf(version.versionId()),
                    relation, groupReason, quality, group.size(), sources,
                    groupReason == null && assessments.get(0).continuityKey() != null
                            ? assessments.get(0).continuityKey() : null));
            cursor = end;
        }
        return result;
    }

    private static PointAssessment assessPoint(P point, H history, V version, LocalDateTime to) {
        SampleInput sample = point.input();
        String historyReason = sample.historyId() == history.historyId() ? null : HISTORY_UNRESOLVED;
        String versionReason = version == null ? AREA_VERSION_NOT_EFFECTIVE
                : version.areaStatus() == GeofenceRules.AreaStatus.DISABLED ? AREA_DISABLED : null;

        GeofenceGeometry.Coordinate coordinate = coordinate(sample.longitude(), sample.latitude());
        String sourceReason = null;
        if (coordinate == null) sourceReason = INVALID_SOURCE_POINT;
        else if (sample.coordinateSystem() != 0) sourceReason = UNSUPPORTED_CRS;
        else if (version != null && version.coordinateSystem() != GeofenceRules.CoordinateSystem.WGS84)
            sourceReason = CRS_MISMATCH;
        else if (sample.accuracyM() == null || sample.accuracyM().compareTo(BigDecimal.ZERO) <= 0
                || sample.accuracyM().compareTo(BigDecimal.valueOf(100)) > 0)
            sourceReason = INSUFFICIENT_ACCURACY;

        String reason = first(historyReason, versionReason, sourceReason);
        GeofenceGeometry.Relation relation = null;
        if (reason == null) relation = GeofenceGeometry.relation(version.polygon(), coordinate);
        Source source = new Source(Long.toString(sample.eventId()), Long.toString(sample.historyId()),
                GeofenceRules.utcMillis(sample.capturedAt()), GeofenceRules.utcMillis(sample.receivedAt()),
                sample.sourceKind(), sample.coordinateSystem() == 0 ? "WGS84" : null,
                coordinate == null ? null : coordinate.longitudeText(),
                coordinate == null ? null : coordinate.latitudeText(),
                sample.accuracyM() == null ? null : sample.accuracyM().toPlainString());
        ContinuityKey key = reason == null ? new ContinuityKey(sample.sourceKind(), sample.deviceId(),
                sample.installationId(), sample.terminalId(), sample.sourceGrantId(), sample.historyId()) : null;
        return new PointAssessment(reason, relation, source, key, coordinate, sample.accuracyM());
    }

    private static boolean equivalent(List<PointAssessment> values) {
        PointAssessment first = values.get(0);
        if (first.reason() != null || first.relation() == null || first.coordinate() == null) return false;
        for (PointAssessment value : values.subList(1, values.size())) {
            if (value.reason() != null || value.relation() != first.relation()
                    || value.coordinate() == null || !value.coordinate().equals(first.coordinate())
                    || !sameAccuracy(value.accuracyM(), first.accuracyM())
                    || !Objects.equals(value.continuityKey(), first.continuityKey())) return false;
        }
        return true;
    }

    private static GeofenceGeometry.Coordinate coordinate(BigDecimal longitude, BigDecimal latitude) {
        if (!TrackPointRules.coordinates(longitude, latitude)) return null;
        try {
            return GeofenceGeometry.coordinate(longitude.toPlainString(), latitude.toPlainString());
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }

    private static void addStaticBreaks(LocalDateTime from, LocalDateTime to, List<H> histories,
                                        List<V> versions, List<Obs> observations,
                                        Map<BreakKey, LinkedHashSet<String>> breaks) {
        LocalDateTime cursor = from;
        for (H history : histories) {
            if (history.clippedFrom().isAfter(cursor)) {
                addBreak(breaks, cursor, history.clippedFrom(), true, false, NO_AUTHORIZED_HISTORY);
            }
            if (history.clippedTo().isAfter(cursor)) cursor = history.clippedTo();
        }
        if (cursor.isBefore(to)) addBreak(breaks, cursor, to, true, false, NO_AUTHORIZED_HISTORY);

        for (H history : histories) {
            LocalDateTime time = history.clippedFrom();
            while (time.isBefore(history.clippedTo())) {
                V version = versionAt(versions, time);
                if (version == null) {
                    LocalDateTime next = nextVersionStart(versions, time, history.clippedTo());
                    addBreak(breaks, time, next, true, false, AREA_VERSION_NOT_EFFECTIVE);
                    time = next;
                } else if (version.areaStatus() == GeofenceRules.AreaStatus.DISABLED) {
                    LocalDateTime next = min(version.effectiveTo(), history.clippedTo());
                    addBreak(breaks, time, next, true, false, AREA_DISABLED);
                    time = next;
                } else {
                    time = min(version.effectiveTo(), history.clippedTo());
                }
            }
            List<LocalDateTime> times = observations.stream().map(Obs::time)
                    .filter(value -> !value.isBefore(history.clippedFrom())
                            && value.isBefore(history.clippedTo())).toList();
            if (times.isEmpty()) {
                addBreak(breaks, history.clippedFrom(), history.clippedTo(), true, false, NO_SAMPLE);
            } else {
                if (history.clippedFrom().isBefore(times.get(0)))
                    addBreak(breaks, history.clippedFrom(), times.get(0), true, false, LEADING_UNOBSERVED);
                LocalDateTime last = times.get(times.size() - 1);
                if (last.isBefore(history.clippedTo()))
                    addBreak(breaks, last, history.clippedTo(), false, false, TRAILING_UNOBSERVED);
            }
        }
    }

    private static void addPointBreaks(List<Obs> observations, Map<LocalDateTime, Integer> diagnostics,
                                       Map<BreakKey, LinkedHashSet<String>> breaks) {
        for (Obs obs : observations) {
            if (UNKNOWN.equals(obs.relation())) {
                if (obs.reasonCode() != null) addBreak(breaks, obs.time(), obs.time(), true, true, obs.reasonCode());
            } else if (BOUNDARY.equals(obs.relation())) {
                addBreak(breaks, obs.time(), obs.time(), true, true, BOUNDARY_OBSERVATION);
            }
        }
        for (LocalDateTime time : diagnostics.keySet()) {
            addBreak(breaks, time, time, true, true, REJECTED_DIAGNOSTIC);
        }
    }

    private static void addEdgesAndBreaks(List<Obs> observations, List<H> histories,
                                          Map<LocalDateTime, Integer> diagnostics,
                                          List<Boolean> connected,
                                          Map<BreakKey, LinkedHashSet<String>> breaks) {
        for (int i = 0; i + 1 < observations.size(); i++) {
            Obs previous = observations.get(i), next = observations.get(i + 1);
            LinkedHashSet<String> reasons = new LinkedHashSet<>();
            if (!nominal(previous.relation())) {
                if (UNKNOWN.equals(previous.relation()) && previous.reasonCode() != null)
                    reasons.add(previous.reasonCode());
                if (BOUNDARY.equals(previous.relation())) reasons.add(BOUNDARY_OBSERVATION);
            }
            if (!nominal(next.relation())) {
                if (UNKNOWN.equals(next.relation()) && next.reasonCode() != null)
                    reasons.add(next.reasonCode());
                if (BOUNDARY.equals(next.relation())) reasons.add(BOUNDARY_OBSERVATION);
            }
            if (!Objects.equals(previous.historyId(), next.historyId())) reasons.add(HISTORY_CHANGED);
            if (!Objects.equals(previous.versionId(), next.versionId())) reasons.add(AREA_VERSION_CHANGED);
            if (nominal(previous.relation()) && nominal(next.relation())
                    && !Objects.equals(previous.continuityKey(), next.continuityKey())) reasons.add(SOURCE_CHANGED);
            long millis = Duration.between(previous.time(), next.time()).toMillis();
            if (millis <= 0 || millis > MAX_GAP_MILLIS) reasons.add(SAMPLE_GAP);
            if (!coversContinuous(histories, previous.time(), next.time())) reasons.add(NO_AUTHORIZED_HISTORY);
            for (LocalDateTime diagnostic : diagnostics.keySet()) {
                if (diagnostic.isAfter(previous.time()) && diagnostic.isBefore(next.time())) {
                    reasons.add(REJECTED_DIAGNOSTIC);
                    break;
                }
            }
            if (!reasons.isEmpty()) {
                addReasonSet(breaks, previous.time(), next.time(), false, false, reasons);
                connected.add(false);
            } else {
                connected.add(true);
            }
        }
    }

    private static List<Run> makeRuns(List<Obs> observations, List<Boolean> connected) {
        List<RunState> states = new ArrayList<>();
        int i = 0;
        while (i < observations.size()) {
            if (!nominal(observations.get(i).relation())) {
                i++;
                continue;
            }
            int start = i;
            String relation = observations.get(i).relation();
            while (i + 1 < observations.size() && connected.get(i)
                    && nominal(observations.get(i + 1).relation())
                    && relation.equals(observations.get(i + 1).relation())) i++;
            int end = i;
            states.add(new RunState(start, end, relation, observations));
            i++;
        }
        List<Run> result = new ArrayList<>(states.size());
        for (int index = 0; index < states.size(); index++) {
            RunState state = states.get(index);
            Obs first = observations.get(state.first());
            Obs last = observations.get(state.last());
            result.add(new Run("R" + (index + 1),
                    first.historyId() == null ? null : Long.toString(first.historyId()),
                    first.versionId() == null ? null : Long.toString(first.versionId()),
                    state.relation(), GeofenceRules.utcMillis(first.time()), GeofenceRules.utcMillis(last.time()),
                    observations.subList(state.first(), state.last() + 1).stream().map(Obs::id).toList(),
                    state.last() - state.first() + 1));
        }
        return List.copyOf(result);
    }

    private static List<Candidate> makeCandidates(List<Obs> observations, List<Run> runs,
                                                   List<Boolean> connected) {
        List<Candidate> result = new ArrayList<>();
        for (int i = 0; i + 1 < runs.size(); i++) {
            Run before = runs.get(i), after = runs.get(i + 1);
            int beforeLast = observationIndex(before.observationIds().get(before.observationIds().size() - 1));
            int afterFirst = observationIndex(after.observationIds().get(0));
            if (before.sampleTimes() < MIN_SAMPLES_PER_SIDE || after.sampleTimes() < MIN_SAMPLES_PER_SIDE
                    || beforeLast + 1 != afterFirst || !connected.get(beforeLast)) continue;
            String type = OUTSIDE.equals(before.relation()) && INSIDE.equals(after.relation())
                    ? "ENTER_CANDIDATE" : INSIDE.equals(before.relation()) && OUTSIDE.equals(after.relation())
                    ? "EXIT_CANDIDATE" : null;
            if (type == null) continue;
            List<String> beforeIds = before.observationIds();
            List<String> afterIds = after.observationIds();
            result.add(new Candidate("C" + (result.size() + 1), type, before.lastAt(), after.firstAt(),
                    before.historyId(), before.versionId(), before.runId(), after.runId(),
                    beforeIds.subList(beforeIds.size() - 2, beforeIds.size()),
                    afterIds.subList(0, 2), RULE_VERSION));
        }
        return List.copyOf(result);
    }

    private static int observationIndex(String id) {
        return Integer.parseInt(id.substring(1)) - 1;
    }

    private static List<Diagnostic> diagnosticViews(Map<LocalDateTime, Integer> diagnostics) {
        return diagnostics.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new Diagnostic(GeofenceRules.utcMillis(entry.getKey()),
                        entry.getValue(), REJECTED_DIAGNOSTIC))
                .toList();
    }

    private static Summary summary(List<P> samples, List<Obs> observations,
                                    Map<LocalDateTime, Integer> diagnostics,
                                    List<Candidate> candidates) {
        int inside = 0, outside = 0, boundary = 0, unknown = 0;
        for (Obs obs : observations) {
            switch (obs.relation()) {
                case INSIDE -> inside++;
                case OUTSIDE -> outside++;
                case BOUNDARY -> boundary++;
                default -> unknown++;
            }
        }
        int diagnosticCount = diagnostics.values().stream().mapToInt(Integer::intValue).sum();
        int enter = (int) candidates.stream().filter(c -> "ENTER_CANDIDATE".equals(c.type())).count();
        int exit = candidates.size() - enter;
        return new Summary(samples.size(), observations.size(), inside, outside, boundary, unknown,
                diagnosticCount, enter, exit);
    }

    private static List<Break> finalizeBreaks(Map<BreakKey, LinkedHashSet<String>> breaks) {
        return breaks.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new Break(GeofenceRules.utcMillis(entry.getKey().from()),
                        GeofenceRules.utcMillis(entry.getKey().to()),
                        sortedReasons(entry.getValue()), entry.getKey().fromIncluded(),
                        entry.getKey().toIncluded()))
                .toList();
    }

    private static void addBreak(Map<BreakKey, LinkedHashSet<String>> breaks,
                                 LocalDateTime from, LocalDateTime to, boolean fromIncluded,
                                 boolean toIncluded, String reason) {
        if (from == null || to == null || to.isBefore(from)) throw integrity();
        addReasonSet(breaks, from, to, fromIncluded, toIncluded, new LinkedHashSet<>(List.of(reason)));
    }

    private static void addReasonSet(Map<BreakKey, LinkedHashSet<String>> breaks,
                                     LocalDateTime from, LocalDateTime to, boolean fromIncluded,
                                     boolean toIncluded, Set<String> reasons) {
        if (reasons.isEmpty()) return;
        BreakKey key = new BreakKey(from, to, fromIncluded, toIncluded);
        breaks.computeIfAbsent(key, ignored -> new LinkedHashSet<>()).addAll(reasons);
    }

    private static List<String> sortedReasons(Set<String> reasons) {
        return reasons.stream().sorted(Comparator.comparingInt(ExecutionReviewRules::rank)).toList();
    }

    private static H historyAt(List<H> histories, LocalDateTime at) {
        for (H history : histories) {
            if (!at.isBefore(history.clippedFrom()) && at.isBefore(history.clippedTo())) return history;
        }
        return null;
    }

    private static V versionAt(List<V> versions, LocalDateTime at) {
        for (V version : versions) {
            if (!at.isBefore(version.effectiveFrom())
                    && (version.effectiveTo() == null || at.isBefore(version.effectiveTo()))) return version;
        }
        return null;
    }

    private static LocalDateTime nextVersionStart(List<V> versions, LocalDateTime at, LocalDateTime limit) {
        LocalDateTime result = limit;
        for (V version : versions) {
            if (version.effectiveFrom().isAfter(at) && version.effectiveFrom().isBefore(result))
                result = version.effectiveFrom();
        }
        return result;
    }

    private static LocalDateTime min(LocalDateTime first, LocalDateTime second) {
        if (first == null) return second;
        return first.isBefore(second) ? first : second;
    }

    private static boolean coversContinuous(List<H> histories, LocalDateTime from, LocalDateTime to) {
        LocalDateTime cursor = from;
        while (cursor.isBefore(to)) {
            H history = historyAt(histories, cursor);
            if (history == null || !history.clippedTo().isAfter(cursor)) return false;
            cursor = history.clippedTo();
        }
        return true;
    }

    private static boolean nominal(String relation) {
        return INSIDE.equals(relation) || OUTSIDE.equals(relation);
    }

    private static String first(String... reasons) {
        String best = null;
        for (String reason : reasons) {
            if (reason != null && (best == null
                    || observationRank(reason) < observationRank(best))) best = reason;
        }
        return best;
    }

    private static int rank(String reason) {
        return REASON_RANK.getOrDefault(reason, Integer.MAX_VALUE);
    }

    private static int observationRank(String reason) {
        return OBSERVATION_RANK.getOrDefault(reason, Integer.MAX_VALUE);
    }

    private static Map<String, Integer> indexBreakOrder() {
        Map<String, Integer> result = new HashMap<>();
        for (int i = 0; i < BREAK_ORDER.size(); i++) result.put(BREAK_ORDER.get(i), i);
        return Map.copyOf(result);
    }

    private static Map<String, Integer> indexObservationPriority() {
        Map<String, Integer> result = new HashMap<>();
        for (int i = 0; i < OBSERVATION_PRIORITY.size(); i++) result.put(OBSERVATION_PRIORITY.get(i), i);
        return Map.copyOf(result);
    }

    private static boolean sameAccuracy(BigDecimal left, BigDecimal right) {
        if (left == null || right == null) return left == right;
        return left.compareTo(right) == 0;
    }

    private static boolean millis(LocalDateTime value) {
        return value.getYear() >= 1000 && value.getYear() <= 9999
                && value.getNano() % 1_000_000 == 0;
    }

    private static IllegalStateException integrity() {
        return new IllegalStateException("G27 execution review integrity violation");
    }

    private record H(long historyId, LocalDateTime validFrom, LocalDateTime validTo,
                     LocalDateTime clippedFrom, LocalDateTime clippedTo) {
        History view() {
            return new History(Long.toString(historyId), GeofenceRules.utcMillis(validFrom),
                    validTo == null ? null : GeofenceRules.utcMillis(validTo),
                    GeofenceRules.utcMillis(clippedFrom), GeofenceRules.utcMillis(clippedTo));
        }
    }

    private record V(VersionInput input) {
        long versionId() { return input.versionId(); }
        int version() { return input.version(); }
        GeofenceRules.AreaStatus areaStatus() { return input.areaStatus(); }
        GeofenceRules.CoordinateSystem coordinateSystem() { return input.coordinateSystem(); }
        GeofenceGeometry.Polygon polygon() { return input.polygon(); }
        LocalDateTime effectiveFrom() { return input.effectiveFrom(); }
        LocalDateTime effectiveTo() { return input.effectiveTo(); }
        AreaVersion view() {
            return new AreaVersion(Long.toString(input.versionId()), input.version(), input.areaName(),
                    input.areaStatus().name(), input.coordinateSystem().name(),
                    GeofenceRules.utcMillis(input.effectiveFrom()),
                    input.effectiveTo() == null ? null : GeofenceRules.utcMillis(input.effectiveTo()),
                    input.polygon().closedRing().stream()
                            .map(point -> List.of(point.longitudeText(), point.latitudeText())).toList(),
                    input.sourceProvider(), input.sourceReference());
        }
    }

    private record P(SampleInput input) {}

    private record ContinuityKey(int sourceKind, long deviceId, long installationId, long terminalId,
                                 long sourceGrantId, long historyId) {}

    private record PointAssessment(String reason, GeofenceGeometry.Relation relation, Source source,
                                   ContinuityKey continuityKey, GeofenceGeometry.Coordinate coordinate,
                                   BigDecimal accuracyM) {}

    private record Obs(String id, LocalDateTime time, Long historyId, Long versionId, String relation,
                       String reasonCode, String quality, int sampleCount, List<Source> sources,
                       ContinuityKey continuityKey) {
        Observation view() {
            return new Observation(id, GeofenceRules.utcMillis(time),
                    historyId == null ? null : Long.toString(historyId),
                    versionId == null ? null : Long.toString(versionId), relation, reasonCode,
                    quality, sampleCount, sources);
        }
    }

    private record RunState(int first, int last, String relation, List<Obs> observations) {}

    private record BreakKey(LocalDateTime from, LocalDateTime to, boolean fromIncluded, boolean toIncluded)
            implements Comparable<BreakKey> {
        @Override
        public int compareTo(BreakKey other) {
            int compared = from.compareTo(other.from);
            if (compared != 0) return compared;
            compared = to.compareTo(other.to);
            if (compared != 0) return compared;
            compared = Boolean.compare(fromIncluded, other.fromIncluded);
            return compared != 0 ? compared : Boolean.compare(toIncluded, other.toIncluded);
        }
    }
}
