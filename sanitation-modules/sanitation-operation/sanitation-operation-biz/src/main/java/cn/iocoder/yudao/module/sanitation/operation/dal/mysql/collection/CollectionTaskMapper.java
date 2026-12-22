package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionTaskDO;
import org.apache.ibatis.annotations.Mapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface CollectionTaskMapper extends BaseMapperX<CollectionTaskDO> {

    default CollectionTaskDO lock(long project, long id) {
        return selectOne(Wrappers.<CollectionTaskDO>lambdaQuery()
                .eq(CollectionTaskDO::getProjectId, project).eq(CollectionTaskDO::getId, id).last("FOR UPDATE"));
    }


    @Select("SELECT UTC_TIMESTAMP(3)")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    java.time.LocalDateTime databaseTime();
}
