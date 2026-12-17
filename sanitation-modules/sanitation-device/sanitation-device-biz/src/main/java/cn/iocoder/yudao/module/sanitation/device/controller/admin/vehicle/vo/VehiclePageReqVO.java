package cn.iocoder.yudao.module.sanitation.device.controller.admin.vehicle.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class VehiclePageReqVO extends PageParam {
    @Positive
    private Long projectId;
    @Positive
    private Long vehicleId;
    @Size(max = 32)
    private String plateNumber;
}
