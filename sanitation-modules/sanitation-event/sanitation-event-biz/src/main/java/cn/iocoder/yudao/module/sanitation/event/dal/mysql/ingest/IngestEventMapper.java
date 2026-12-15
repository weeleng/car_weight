package cn.iocoder.yudao.module.sanitation.event.dal.mysql.ingest;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.event.dal.dataobject.ingest.IngestEventDO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.math.BigDecimal;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface IngestEventMapper extends BaseMapperX<IngestEventDO> {
    default IngestEventDO findBySource(long tenantId, byte[] issuer, byte[] deviceUid, BigDecimal epoch, BigDecimal eventSeq) {
        return selectOne(Wrappers.<IngestEventDO>lambdaQuery()
                .eq(IngestEventDO::getTenantId, tenantId)
                .eq(IngestEventDO::getIssuer, issuer).eq(IngestEventDO::getDeviceUid, deviceUid)
                .eq(IngestEventDO::getEpoch, epoch).eq(IngestEventDO::getEventSeq, eventSeq));
    }

    default IngestEventDO findTenantEvent(long tenantId, long id) {
        return selectOne(Wrappers.<IngestEventDO>lambdaQuery()
                .eq(IngestEventDO::getTenantId, tenantId)
                .eq(IngestEventDO::getId, id));
    }
}
