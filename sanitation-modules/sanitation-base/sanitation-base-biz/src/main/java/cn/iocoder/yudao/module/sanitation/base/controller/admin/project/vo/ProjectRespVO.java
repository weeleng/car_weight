package cn.iocoder.yudao.module.sanitation.base.controller.admin.project.vo;

import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.project.ProjectDO;

public record ProjectRespVO(Long id, String projectCode, String projectName, Integer status, String remark) {
    public static ProjectRespVO from(ProjectDO row) {
        return new ProjectRespVO(row.getId(), row.getProjectCode(), row.getProjectName(), row.getStatus(), row.getRemark());
    }
}
