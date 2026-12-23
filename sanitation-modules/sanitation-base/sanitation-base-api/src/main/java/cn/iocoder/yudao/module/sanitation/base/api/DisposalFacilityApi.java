package cn.iocoder.yudao.module.sanitation.base.api;

public interface DisposalFacilityApi {
    record Snapshot(long id, int version, String name, String operator, String address, int wasteMask) {}

    Snapshot requireEnabled(long project, long facility);
}
