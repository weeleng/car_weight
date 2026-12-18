package cn.iocoder.yudao.module.sanitation.device.controller.admin.device.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class DevicePageReqVO extends PageParam {
    @Positive
    private Long projectId;
    @Positive
    private Long deviceId;
}
