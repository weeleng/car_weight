package cn.iocoder.yudao.module.sanitation.device.api;

import java.time.LocalDateTime;

public interface CollectionVehicleApi {

    record Snapshot(long historyId, String plateNumber, String wasteType, LocalDateTime databaseTime) {}

    /** The caller holds the authorized project lock in the same transaction. */
    void lockAssignedTaskVehicle(long projectId, long vehicleId);

    Snapshot lockCurrent(long projectId, long vehicleId);
}
