package cn.iocoder.yudao.module.sanitation.base.controller.admin.project.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ProjectPageReqVO extends PageParam {
    @Size(max = 256)
    private String name;


}
