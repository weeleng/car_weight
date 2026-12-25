package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionScheduleVersionDO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CollectionScheduleVersionMapper extends BaseMapperX<CollectionScheduleVersionDO> {

    default CollectionScheduleVersionDO selectByRequest(long tenant, long project, String requestId) {
        return selectOne(Wrappers.<CollectionScheduleVersionDO>lambdaQuery()
                .eq(CollectionScheduleVersionDO::getTenantId, tenant)
                .eq(CollectionScheduleVersionDO::getProjectId, project)
                .eq(CollectionScheduleVersionDO::getRequestId, requestId));
    }

    default CollectionScheduleVersionDO selectByVersionId(long tenant, long project, long scheduleId,
                                                           long versionId) {
        return selectOne(Wrappers.<CollectionScheduleVersionDO>lambdaQuery()
                .eq(CollectionScheduleVersionDO::getTenantId, tenant)
                .eq(CollectionScheduleVersionDO::getProjectId, project)
                .eq(CollectionScheduleVersionDO::getScheduleId, scheduleId)
                .eq(CollectionScheduleVersionDO::getId, versionId));
    }

    default CollectionScheduleVersionDO selectByVersion(long tenant, long project, long scheduleId, int version) {
        return selectOne(Wrappers.<CollectionScheduleVersionDO>lambdaQuery()
                .eq(CollectionScheduleVersionDO::getTenantId, tenant)
                .eq(CollectionScheduleVersionDO::getProjectId, project)
                .eq(CollectionScheduleVersionDO::getScheduleId, scheduleId)
                .eq(CollectionScheduleVersionDO::getVersion, version));
    }
}
