package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.delivery;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.delivery.TransportBatchDO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TransportBatchMapper extends BaseMapperX<TransportBatchDO> {

    default TransportBatchDO lock(long project, long id) {
        return selectOne(Wrappers.<TransportBatchDO>lambdaQuery().eq(TransportBatchDO::getProjectId, project)
                .eq(TransportBatchDO::getId, id).last("FOR UPDATE"));
    }
    @org.apache.ibatis.annotations.Select("SELECT UTC_TIMESTAMP(3)")
    @org.apache.ibatis.annotations.Options(useCache = false, flushCache = org.apache.ibatis.annotations.Options.FlushCachePolicy.TRUE)
    java.time.LocalDateTime databaseTime();
}
