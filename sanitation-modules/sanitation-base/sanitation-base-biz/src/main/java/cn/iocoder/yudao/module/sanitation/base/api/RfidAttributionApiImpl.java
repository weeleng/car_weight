package cn.iocoder.yudao.module.sanitation.base.api;

import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.producer.ProducerDO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.rfidbinding.RfidBindingDO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.servicepoint.ServicePointDO;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.producer.ProducerMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.rfidbinding.RfidBindingMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.servicepoint.ServicePointMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Objects;

@Service
public class RfidAttributionApiImpl implements RfidAttributionApi {
    private final RfidBindingMapper bindings;
    private final ProducerMapper producers;
    private final ServicePointMapper points;

    public RfidAttributionApiImpl(RfidBindingMapper bindings, ProducerMapper producers, ServicePointMapper points) {
        this.bindings = bindings;
        this.producers = producers;
        this.points = points;
    }

    @Override
    public Binding findAt(long tenant, Identification key, Instant occurredAt) {
        if (tenant <= 0 || !Objects.equals(tenant, TenantContextHolder.getTenantId()) || TenantContextHolder.isIgnore()) {
            throw new IllegalStateException("RFID attribution requires a trusted tenant context");
        }
        var at = LocalDateTime.ofInstant(occurredAt, ZoneOffset.UTC);
        var rows = bindings.selectList(Wrappers.<RfidBindingDO>lambdaQuery().eq(RfidBindingDO::getTenantId, tenant)
                .eq(RfidBindingDO::getIdentificationType, key.type()).eq(RfidBindingDO::getIdentificationNamespace, key.namespace())
                .eq(RfidBindingDO::getIdentificationValue, key.value()).le(RfidBindingDO::getValidFrom, at)
                .and(query -> query.isNull(RfidBindingDO::getValidTo).or().gt(RfidBindingDO::getValidTo, at)).last("LIMIT 2"));
        if (rows.isEmpty()) return null;
        if (rows.size() != 1) throw new IllegalStateException("Overlapping RFID binding history");
        var row = rows.get(0);
        var producer = producers.selectOne(Wrappers.<ProducerDO>lambdaQuery().eq(ProducerDO::getTenantId, tenant)
                .eq(ProducerDO::getProjectId, row.getProjectId()).eq(ProducerDO::getId, row.getProducerId()));
        if (producer == null) throw new IllegalStateException("Missing historical RFID producer");
        String pointName = null;
        if (row.getServicePointId() != null) {
            var point = points.selectOne(Wrappers.<ServicePointDO>lambdaQuery().eq(ServicePointDO::getTenantId, tenant)
                    .eq(ServicePointDO::getProjectId, row.getProjectId()).eq(ServicePointDO::getProducerId, row.getProducerId())
                    .eq(ServicePointDO::getId, row.getServicePointId()));
            if (point == null) throw new IllegalStateException("Missing historical RFID service point");
            pointName = point.getPointName();
        }
        return new Binding(row.getId(), row.getProjectId(), row.getProducerId(), row.getServicePointId(),
                row.getCapacityLiter(), producer.getProducerName(), pointName);
    }
}
