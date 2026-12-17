package cn.iocoder.yudao.module.sanitation.base.controller.admin.projectuser.vo;

import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.projectuser.ProjectUserDO;

import java.time.Instant;
import java.time.ZoneOffset;

public record ProjectUserRespVO(Long id, Long projectId, Long userId, Long version, Integer accessRole,
                               Instant validFrom, Instant validTo, String creator) {
    public static ProjectUserRespVO from(ProjectUserDO row) {
        return new ProjectUserRespVO(row.getId(), row.getProjectId(), row.getUserId(), row.getVersion(),
                row.getAccessRole(), row.getValidFrom().toInstant(ZoneOffset.UTC),
                row.getValidTo() == null ? null : row.getValidTo().toInstant(ZoneOffset.UTC), row.getCreator());
    }
}
