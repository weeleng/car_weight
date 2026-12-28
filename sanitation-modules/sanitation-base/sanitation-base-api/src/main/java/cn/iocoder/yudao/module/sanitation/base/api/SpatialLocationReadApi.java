package cn.iocoder.yudao.module.sanitation.base.api;

public interface SpatialLocationReadApi {
    enum ObjectType { PRODUCER, SERVICE_POINT }

    record Current(long projectId, ObjectType type, long producerId, Long servicePointId,
                   boolean effective, String state, int version, Long versionId, String actedAt,
                   String coordinateSystem, String longitude, String latitude, String accuracyM) {}

    Current current(long projectId, ObjectType type, long producerId, Long servicePointId);
}
