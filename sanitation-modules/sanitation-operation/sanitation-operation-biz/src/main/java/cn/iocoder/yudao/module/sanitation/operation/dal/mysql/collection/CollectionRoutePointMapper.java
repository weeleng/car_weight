package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionRoutePointDO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface CollectionRoutePointMapper extends BaseMapperX<CollectionRoutePointDO> {

    default List<CollectionRoutePointDO> listByVersion(long tenant, long project, long routeId,
                                                       long routeVersionId) {
        return selectList(Wrappers.<CollectionRoutePointDO>lambdaQuery()
                .eq(CollectionRoutePointDO::getTenantId, tenant)
                .eq(CollectionRoutePointDO::getProjectId, project)
                .eq(CollectionRoutePointDO::getRouteId, routeId)
                .eq(CollectionRoutePointDO::getRouteVersionId, routeVersionId)
                .orderByAsc(CollectionRoutePointDO::getSequenceNo)
                .orderByAsc(CollectionRoutePointDO::getId));
    }
}
