package cn.iocoder.yudao.module.sanitation.gis.controller.admin.vo;

import java.util.List;

public final class ExecutionReviewVO {
    private ExecutionReviewVO() {}

    public record ExecutionReviewResponse(
            String mode, String projectId, String vehicleId, String geofenceId,
            String from, String to, String timeBasis, String queriedAt,
            String ruleVersion, String interpretation, Limits limits,
            boolean completeForSnapshot,
            List<History> histories, List<AreaVersion> versions,
            List<Observation> observations, List<Diagnostic> diagnostics,
            List<Run> runs, List<Candidate> candidates, List<Break> breaks,
            Summary summary, TaskSnapshot task) {
        public ExecutionReviewResponse {
            histories = List.copyOf(histories);
            versions = List.copyOf(versions);
            observations = List.copyOf(observations);
            diagnostics = List.copyOf(diagnostics);
            runs = List.copyOf(runs);
            candidates = List.copyOf(candidates);
            breaks = List.copyOf(breaks);
        }
    }

    public record Limits(int maxHours, int maxPoints, int maxRejected, int maxGapSeconds,
                         int minSamplesPerSide, int maxHistoryWindows, int maxAreaVersions) {}

    public record History(String historyId, String validFrom, String validTo,
                          String windowFrom, String windowTo) {}

    public record AreaVersion(String versionId, int version, String areaName, String areaStatus,
                              String coordinateSystem, String effectiveFrom, String effectiveTo,
                              List<List<String>> polygon, String sourceProvider, String sourceReference) {
        public AreaVersion {
            polygon = polygon.stream().map(List::copyOf).toList();
        }
    }

    public record Observation(String observationId, String capturedAt, String historyId,
                              String versionId, String relation, String reasonCode, String quality,
                              int sampleCount, List<Source> sources) {
        public Observation {
            sources = List.copyOf(sources);
        }
    }

    public record Source(String eventId, String historyId, String capturedAt, String receivedAt,
                         Integer sourceKind, String coordinateSystem, String longitude,
                         String latitude, String accuracyM) {}

    public record Diagnostic(String capturedAt, int count, String reasonCode) {}

    public record Run(String runId, String historyId, String versionId, String relation,
                      String firstAt, String lastAt, List<String> observationIds, int sampleTimes) {
        public Run {
            observationIds = List.copyOf(observationIds);
        }
    }

    public record Candidate(String candidateId, String type, String from, String to,
                            String historyId, String versionId, String beforeRunId, String afterRunId,
                            List<String> beforeSupport, List<String> afterSupport, String ruleVersion) {
        public Candidate {
            beforeSupport = List.copyOf(beforeSupport);
            afterSupport = List.copyOf(afterSupport);
        }
    }

    public record Break(String from, String to, List<String> reasonCodes,
                        boolean fromIncluded, boolean toIncluded) {
        public Break {
            reasonCodes = List.copyOf(reasonCodes);
        }
    }

    public record Summary(int pointCount, int observationCount, int insideCount, int outsideCount,
                          int boundaryCount, int unknownCount, int diagnosticCount,
                          int enterCandidateCount, int exitCandidateCount) {}

    public record TaskSnapshot(String taskId, int taskVersion, String projectId, String vehicleId,
                               String planId, String name, int status, String workDate,
                               String plannedStart, String plannedEnd, String actualStart, String actualEnd,
                               List<TaskPoint> currentPoints, Origin origin) {
        public TaskSnapshot {
            currentPoints = List.copyOf(currentPoints);
        }
    }

    public record TaskPoint(String pointId, String producerId, String servicePointId,
                            String producerName, String pointName, int sequenceNo,
                            Integer result, String resultAt) {}

    public record Origin(String state, Generation generation, Route route, Schedule schedule) {}

    public record Generation(String generationId, String generatedAt, String planId, String taskId) {}

    public record Route(String routeId, String routeVersionId, int version, String name,
                        List<RoutePoint> points) {
        public Route {
            points = List.copyOf(points);
        }
    }

    public record RoutePoint(String producerId, String servicePointId, String producerName,
                             String pointName, int sequenceNo) {}

    public record Schedule(String scheduleId, String scheduleVersionId, int version, String name) {}
}
