package cn.iocoder.yudao.module.sanitation.device.api;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TrackVehicleApi {
    record Installation(long deviceId, long installationId, long historyId, String plate, String waste) {}
    record Vehicle(long vehicleId, long historyId, String plate, LocalDateTime validFrom) {}
    record HistoryWindow(long historyId, LocalDateTime validFrom, LocalDateTime validTo) {}
    record Page(long total, List<Vehicle> vehicles) {
        public Page { vehicles = List.copyOf(vehicles); }
    }

    Optional<Installation> resolve(long tenant, long project, long vehicle, String issuer, String deviceUid,
                                   long terminal, long grant, LocalDateTime capturedAt);

    Page current(long tenant, long project, LocalDateTime now, int limit, long offset);

    Page currentKitchen(long tenant, long project, LocalDateTime now, int limit, long offset);

    boolean hasHistory(long tenant, long project, long vehicle, LocalDateTime from, LocalDateTime to);

    List<HistoryWindow> historyWindows(long tenant, long project, long vehicle,
                                       LocalDateTime from, LocalDateTime to);

    Optional<Vehicle> currentById(long tenant, long project, long vehicle, LocalDateTime at);
}
