package cn.iocoder.yudao.module.sanitation.base.controller.admin.location.vo;

public final class SpatialLocationVO {
    private SpatialLocationVO() {}

    public record PositionView(String longitude, String latitude, String coordinateSystem, String sourceKind,
                               String sourceProvider, String sourceReference, String accuracyM) {}

    public record VersionView(String versionId, int version, String state, PositionView position,
                              String objectNameSnapshot, String addressSnapshot, String actorUserId,
                              String actedAt, String reason) {}

    public record LocationView(String projectId, String type, String producerId, String servicePointId,
                               String name, String address, int archiveStatus, Integer parentStatus,
                               boolean effective, String state, int version, VersionView latest) {}

    public record VersionResult(String projectId, String type, String producerId, String servicePointId,
                                String versionId, int version, String state) {}
}
