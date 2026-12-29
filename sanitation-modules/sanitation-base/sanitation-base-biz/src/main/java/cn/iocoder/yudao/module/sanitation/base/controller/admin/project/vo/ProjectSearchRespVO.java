package cn.iocoder.yudao.module.sanitation.base.controller.admin.project.vo;

import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.project.ProjectDO;

public record ProjectSearchRespVO(Long id, String projectCode, String projectName) {

    public static ProjectSearchRespVO from(ProjectDO row) {
        return new ProjectSearchRespVO(row.getId(), row.getProjectCode(), row.getProjectName());
    }

}
