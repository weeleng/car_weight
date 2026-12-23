package cn.iocoder.yudao.module.sanitation.device.api;

import java.time.LocalDateTime;
import java.util.List;

public interface DeliveryVehicleApi {
    record Snapshot(long historyId, String plate, String wasteType, boolean historicalEntry) {}
    record Option(String id, String plate, String wasteType) {}
    record Options(List<Option> list, long total) {}

    Snapshot lockWindow(long project, long vehicle, LocalDateTime start, LocalDateTime departed);

    Options options(long project, LocalDateTime start, LocalDateTime departed, int page, int size);
}
