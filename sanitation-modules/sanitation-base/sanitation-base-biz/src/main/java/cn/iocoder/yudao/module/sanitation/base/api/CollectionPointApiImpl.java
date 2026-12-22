package cn.iocoder.yudao.module.sanitation.base.api;

import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.producer.ProducerDO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.servicepoint.ServicePointDO;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.producer.ProducerMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.servicepoint.ServicePointMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@RequiredArgsConstructor
public class CollectionPointApiImpl implements CollectionPointApi {

    private final ProjectAccessApi access;
    private final ProducerMapper producers;
    private final ServicePointMapper points;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Snapshot requireActive(long projectId, long producerId, Long pointId) {
        long tenant = access.requireTenant();
        access.requireProject(projectId);
        var producer = producers.selectOne(Wrappers.<ProducerDO>lambdaQuery()
                .eq(ProducerDO::getTenantId, tenant).eq(ProducerDO::getProjectId, projectId)
                .eq(ProducerDO::getId, producerId).eq(ProducerDO::getStatus, 0));
        if (producer == null) {
            throw exception(FORBIDDEN);
        }
        if (pointId == null) {
            return new Snapshot(producer.getProducerName(), null);
        }
        var point = points.selectOne(Wrappers.<ServicePointDO>lambdaQuery()
                .eq(ServicePointDO::getTenantId, tenant).eq(ServicePointDO::getProjectId, projectId)
                .eq(ServicePointDO::getProducerId, producerId).eq(ServicePointDO::getId, pointId)
                .eq(ServicePointDO::getStatus, 0));
        if (point == null) {
            throw exception(FORBIDDEN);
        }
        return new Snapshot(producer.getProducerName(), point.getPointName());
    }
}
