package cn.iocoder.yudao.module.sanitation.base.dal.mysql.project;

import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.project.ProjectDO;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import java.time.LocalDateTime;

@Mapper
public interface ProjectMapper extends BaseMapperX<ProjectDO> {
    @Select("SELECT UTC_TIMESTAMP(3)")
    LocalDateTime databaseTime();

    default ProjectDO lock(long projectId, long tenantId) {
        return selectOne(com.baomidou.mybatisplus.core.toolkit.Wrappers.<ProjectDO>lambdaQuery()
                .eq(ProjectDO::getTenantId, tenantId).eq(ProjectDO::getId, projectId).last("FOR UPDATE"));
    }


    @Select("""
            SELECT EXISTS(SELECT 1 FROM sanitation_producer WHERE tenant_id=#{tenant} AND project_id=#{project} AND deleted=0 AND status=0)
                OR EXISTS(SELECT 1 FROM sanitation_vehicle_history WHERE tenant_id=#{tenant} AND project_id=#{project} AND valid_to IS NULL)
                OR EXISTS(SELECT 1 FROM sanitation_device_installation WHERE tenant_id=#{tenant} AND project_id=#{project} AND valid_to IS NULL)
                OR EXISTS(SELECT 1 FROM sanitation_rfid_binding WHERE tenant_id=#{tenant} AND project_id=#{project} AND valid_to IS NULL)
            """)
    boolean hasOperationalDependencies(@org.apache.ibatis.annotations.Param("tenant") long tenant,
                                       @org.apache.ibatis.annotations.Param("project") long project);
}
