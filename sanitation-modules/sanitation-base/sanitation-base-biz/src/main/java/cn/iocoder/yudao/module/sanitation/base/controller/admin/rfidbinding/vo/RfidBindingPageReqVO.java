package cn.iocoder.yudao.module.sanitation.base.controller.admin.rfidbinding.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class RfidBindingPageReqVO extends PageParam {
    @Positive
    private Long projectId;
    @Size(max = 32)
    private String identificationType;
    @Size(max = 64)
    private String identificationNamespace;
    @Size(max = 256)
    private String identificationValue;
}
