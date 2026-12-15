package cn.iocoder.yudao.module.sanitation.event.dal.mysql.ingest;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.event.dal.dataobject.ingest.IngestOutboxDO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface IngestOutboxMapper extends BaseMapperX<IngestOutboxDO> {
    default IngestOutboxDO findMessage(long tenantId, long eventId, byte[] type) {
        return selectOne(Wrappers.<IngestOutboxDO>lambdaQuery()
                .select(IngestOutboxDO::getId, IngestOutboxDO::getEventId, IngestOutboxDO::getTenantId,
                        IngestOutboxDO::getMessageType, IngestOutboxDO::getMessagePayload, IngestOutboxDO::getStatus)
                .eq(IngestOutboxDO::getTenantId, tenantId)
                .eq(IngestOutboxDO::getEventId, eventId)
                .eq(IngestOutboxDO::getMessageType, type));
    }
}
