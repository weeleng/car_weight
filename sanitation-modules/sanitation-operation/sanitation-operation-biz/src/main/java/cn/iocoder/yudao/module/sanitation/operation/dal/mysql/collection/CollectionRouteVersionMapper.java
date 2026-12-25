package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionRouteVersionDO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CollectionRouteVersionMapper extends BaseMapperX<CollectionRouteVersionDO> {

    default CollectionRouteVersionDO selectByRequest(long tenant, long project, String requestId) {
        return selectOne(Wrappers.<CollectionRouteVersionDO>lambdaQuery()
                .eq(CollectionRouteVersionDO::getTenantId, tenant)
                .eq(CollectionRouteVersionDO::getProjectId, project)
                .eq(CollectionRouteVersionDO::getRequestId, requestId));
    }

    default CollectionRouteVersionDO selectByVersionId(long tenant, long project, long routeId, long versionId) {
        return selectOne(Wrappers.<CollectionRouteVersionDO>lambdaQuery()
                .eq(CollectionRouteVersionDO::getTenantId, tenant)
                .eq(CollectionRouteVersionDO::getProjectId, project)
                .eq(CollectionRouteVersionDO::getRouteId, routeId)
                .eq(CollectionRouteVersionDO::getId, versionId));
    }

    default CollectionRouteVersionDO selectByVersion(long tenant, long project, long routeId, int version) {
        return selectOne(Wrappers.<CollectionRouteVersionDO>lambdaQuery()
                .eq(CollectionRouteVersionDO::getTenantId, tenant)
                .eq(CollectionRouteVersionDO::getProjectId, project)
                .eq(CollectionRouteVersionDO::getRouteId, routeId)
                .eq(CollectionRouteVersionDO::getVersion, version));
    }
}
