package cn.iocoder.yudao.module.sanitation.device.controller.admin.vehicle.vo;

public record VehicleSearchRespVO(Long id, String vehicleCode, String plateNumber, Long projectId,
                                  String projectName, String wasteType, Integer status) {
}
