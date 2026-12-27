package cn.iocoder.yudao.module.sanitation.gis.controller.admin.vo;

import java.util.List;

public final class GeofenceVO {
    private GeofenceVO() {}

    public record AreaView(String projectId, String geofenceId, String code, String areaType,
                           VersionView latestVersion) {}

    public record VersionView(String versionId, int version, String areaName, String areaStatus,
                              String actionType, String coordinateSystem, List<List<String>> polygon,
                              int vertexCount, String sourceProvider, String sourceReference, String reason,
                              String actorUserId, String effectiveFrom, String effectiveTo) {}

    public record VersionResult(String projectId, String geofenceId, String versionId, int version,
                                String areaStatus, String effectiveFrom) {}

    public record VerificationResponse(String queriedAt, String projectId, String geofenceId,
                                       VersionView areaVersion, String mode, String interpretation,
                                       List<VerificationItem> items, Summary summary, String nextCursor) {}

    public record VerificationItem(String result, String reasonCode, String quality, Source source) {}

    public sealed interface Source permits VehiclePoint, ObjectPoint {}

    public record VehiclePoint(String kind, String vehicleId, String historyId, String eventId,
                               String capturedAt, String receivedAt, Integer sourceKind,
                               String positionState, String coordinateSystem, String longitude,
                               String latitude, String accuracyM) implements Source {}

    public record ObjectPoint(String kind, String type, String producerId, String servicePointId,
                              int locationVersion, String locationVersionId, String locationState,
                              boolean effective, String actedAt, String coordinateSystem,
                              String longitude, String latitude, String accuracyM) implements Source {}

    public record Summary(int inside, int outside, int boundary, int unknown, int total) {}
}
