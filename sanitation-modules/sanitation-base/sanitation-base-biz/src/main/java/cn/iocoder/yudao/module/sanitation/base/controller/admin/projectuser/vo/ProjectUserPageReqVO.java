package cn.iocoder.yudao.module.sanitation.base.controller.admin.projectuser.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ProjectUserPageReqVO extends PageParam {
    @NotNull
    @Positive
    private Long projectId;

    @Positive
    private Long userId;
}
