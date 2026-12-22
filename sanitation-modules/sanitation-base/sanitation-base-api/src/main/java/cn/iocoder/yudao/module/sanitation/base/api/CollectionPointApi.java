package cn.iocoder.yudao.module.sanitation.base.api;

public interface CollectionPointApi {

    record Snapshot(String producerName, String pointName) {}

    Snapshot requireActive(long projectId, long producerId, Long pointId);
}
