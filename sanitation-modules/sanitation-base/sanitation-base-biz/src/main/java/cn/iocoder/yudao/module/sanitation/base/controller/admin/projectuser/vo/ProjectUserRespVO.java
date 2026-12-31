package cn.iocoder.yudao.module.sanitation.base.controller.admin.projectuser.vo;

import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.projectuser.ProjectUserDO;
import cn.iocoder.yudao.module.sanitation.base.service.projectuser.ProjectUserService.MemberView;

import java.time.Instant;
import java.time.ZoneOffset;

public record ProjectUserRespVO(Long id, Long projectId, String projectCode, String projectName,
                               Long userId, String username, String nickname, Long version, Integer accessRole,
                               Instant validFrom, Instant validTo, String creator) {
    public static ProjectUserRespVO from(ProjectUserDO row) {
        return new ProjectUserRespVO(row.getId(), row.getProjectId(), null, null, row.getUserId(),
                null, null, row.getVersion(), row.getAccessRole(), row.getValidFrom().toInstant(ZoneOffset.UTC),
                row.getValidTo() == null ? null : row.getValidTo().toInstant(ZoneOffset.UTC), row.getCreator());
    }

    public static ProjectUserRespVO from(MemberView view) {
        ProjectUserDO row = view.member();
        return new ProjectUserRespVO(row.getId(), row.getProjectId(), view.projectCode(), view.projectName(),
                row.getUserId(), view.username(), view.nickname(), row.getVersion(), row.getAccessRole(),
                row.getValidFrom().toInstant(ZoneOffset.UTC),
                row.getValidTo() == null ? null : row.getValidTo().toInstant(ZoneOffset.UTC), row.getCreator());
    }
}
