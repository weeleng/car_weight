package cn.iocoder.yudao.module.sanitation.device.api;

import java.time.Instant;

public interface VehicleAttributionApi {
    record Assignment(long historyId, String wasteType, String plateNumber, String projectName) {}

    Assignment findAt(long tenantId, long projectId, long vehicleId, Instant occurredAt);
}
