package cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class WeighingPageReqVO extends PageParam {
    @Positive private Long projectId;
    @Positive private Long vehicleId;
    @Positive private Long producerId;
    @Positive private Long servicePointId;
}
