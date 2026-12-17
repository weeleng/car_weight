package cn.iocoder.yudao.module.sanitation.device.controller.admin.device.vo;

import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.device.DeviceDO;
import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.deviceinstallation.DeviceInstallationDO;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;

public record DeviceRespVO(Long id, String deviceCode, String deviceName, String issuer, String deviceUid,
                           String manufacturer, String model, Integer status, String remark, Long projectId,
                           Long vehicleId, Long terminalId, Long sourceGrantId, Long version,
                           Instant validFrom, Instant validTo) {
    public static DeviceRespVO from(DeviceDO row, DeviceInstallationDO install) {
        return new DeviceRespVO(row.getId(), row.getDeviceCode(), row.getDeviceName(),
                new String(row.getIssuer(), StandardCharsets.US_ASCII), new String(row.getDeviceUid(), StandardCharsets.US_ASCII),
                row.getManufacturer(), row.getModel(), row.getStatus(), row.getRemark(),
                install == null ? null : install.getProjectId(), install == null ? null : install.getVehicleId(),
                install == null ? null : install.getTerminalId(), install == null ? null : install.getSourceGrantId(),
                install == null ? 0L : install.getVersion(), install == null ? null : install.getValidFrom().toInstant(ZoneOffset.UTC),
                install == null || install.getValidTo() == null ? null : install.getValidTo().toInstant(ZoneOffset.UTC));
    }
}
