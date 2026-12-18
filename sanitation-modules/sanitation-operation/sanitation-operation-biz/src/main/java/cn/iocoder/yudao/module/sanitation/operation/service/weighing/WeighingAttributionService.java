package cn.iocoder.yudao.module.sanitation.operation.service.weighing;

import cn.iocoder.yudao.module.sanitation.base.api.RfidAttributionApi;
import cn.iocoder.yudao.module.sanitation.base.api.RfidAttributionApi.Identification;
import cn.iocoder.yudao.module.sanitation.device.api.VehicleAttributionApi;
import cn.iocoder.yudao.module.sanitation.event.api.ingest.IngestEventApi;
import cn.iocoder.yudao.module.sanitation.operation.model.weighing.BinMeasurement;
import cn.iocoder.yudao.module.sanitation.operation.model.weighing.StandardWeighingEvent;
import org.springframework.stereotype.Service;

@Service
public class WeighingAttributionService {
    private final RfidAttributionApi rfid;
    private final VehicleAttributionApi vehicles;
    private final IngestEventApi originals;

    public WeighingAttributionService(RfidAttributionApi rfid, VehicleAttributionApi vehicles, IngestEventApi originals) {
        this.rfid = rfid;
        this.vehicles = vehicles;
        this.originals = originals;
    }

    record Resolution(String status, String identificationStatus, Identification key, RfidAttributionApi.Binding binding) {}

    VehicleAttributionApi.Assignment vehicle(StandardWeighingEvent event) {
        var original = originals.findCommitted(event.tenantId(), event.sourceEventId())
                .orElseThrow(() -> new IllegalStateException("Missing trusted weighing original"));
        if (original.id() != event.sourceEventId() || original.tenantId() != event.tenantId()
                || original.projectId() != event.projectId() || original.vehicleId() != event.vehicleId()) {
            throw new IllegalStateException("Weighing projection does not match the committed original");
        }
        return credibleTime(event) ? vehicles.findAt(event.tenantId(), event.projectId(), event.vehicleId(), event.occurredAt()) : null;
    }

    Resolution bin(StandardWeighingEvent event, BinMeasurement bin, VehicleAttributionApi.Assignment assignment) {
        if (bin.identificationValue() == null || bin.identificationValue().length == 0) {
            return resolution("UNATTRIBUTED", "NOT_REPORTED");
        }
        if ("INVALID".equals(bin.identificationStatus())) {
            return resolution("IDENTIFICATION_INVALID", "INVALID");
        }
        if (!"VERIFIED".equals(bin.identificationStatus()) || !"ISO15693_UID".equals(bin.identificationType())) {
            // Keep the G13 vendor adapter projection and original bytes.
            return resolution("UNVERIFIED_SOURCE_ZONE".equals(event.timeQuality())
                    ? "UNATTRIBUTED" : "IDENTIFICATION_UNVERIFIED", "REPORTED_UNVERIFIED");
        }
        Identification key;
        try {
            key = new Identification("ISO15693_UID", "GLOBAL", bin.identificationValue());
        } catch (IllegalArgumentException exception) {
            return resolution("IDENTIFICATION_INVALID", "INVALID");
        }
        if (!credibleTime(event)) return new Resolution("TIME_UNTRUSTED", "VERIFIED", key, null);
        if (assignment == null) return new Resolution("VEHICLE_UNRESOLVED", "VERIFIED", key, null);
        var historical = rfid.findAt(event.tenantId(), key, event.occurredAt());
        if (historical == null) return new Resolution("UNBOUND", "VERIFIED", key, null);
        if (historical.projectId() != event.projectId()) return new Resolution("PROJECT_MISMATCH", "VERIFIED", key, null);
        return new Resolution("RESOLVED", "VERIFIED", key, historical);
    }

    private static Resolution resolution(String status, String identificationStatus) {
        return new Resolution(status, identificationStatus, null, null);
    }

    private static boolean credibleTime(StandardWeighingEvent event) {
        return event.occurredAt() != null && "VERIFIED_DEVICE_TIME".equals(event.timeQuality());
    }
}
