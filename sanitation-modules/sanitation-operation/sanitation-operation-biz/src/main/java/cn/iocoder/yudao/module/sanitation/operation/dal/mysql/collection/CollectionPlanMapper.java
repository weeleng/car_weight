package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionPlanDO;
import org.apache.ibatis.annotations.Mapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;

@Mapper
public interface CollectionPlanMapper extends BaseMapperX<CollectionPlanDO> {

    default CollectionPlanDO lock(long project, long id) {
        return selectOne(Wrappers.<CollectionPlanDO>lambdaQuery()
                .eq(CollectionPlanDO::getProjectId, project).eq(CollectionPlanDO::getId, id).last("FOR UPDATE"));
    }
}
