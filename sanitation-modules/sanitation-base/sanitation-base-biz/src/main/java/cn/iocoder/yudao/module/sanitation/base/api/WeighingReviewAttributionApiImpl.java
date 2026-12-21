package cn.iocoder.yudao.module.sanitation.base.api;

import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.producer.ProducerDO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.servicepoint.ServicePointDO;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.producer.ProducerMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.servicepoint.ServicePointMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class WeighingReviewAttributionApiImpl implements WeighingReviewAttributionApi {
    private final ProjectAccessApi access;
    private final ProducerMapper producers;
    private final ServicePointMapper points;

    public WeighingReviewAttributionApiImpl(ProjectAccessApi access, ProducerMapper producers, ServicePointMapper points) {
        this.access = access;
        this.producers = producers;
        this.points = points;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Names resolve(long tenantId, long projectId, long producerId, Long pointId) {
        if (access.requireTenant() != tenantId) throw exception(FORBIDDEN);
        access.requireProject(projectId);
        var producer = producers.selectOne(Wrappers.<ProducerDO>lambdaQuery()
                .eq(ProducerDO::getId, producerId).eq(ProducerDO::getTenantId, tenantId)
                .eq(ProducerDO::getProjectId, projectId).eq(ProducerDO::getStatus, 0));
        if (producer == null) throw exception(BAD_REQUEST);
        if (pointId == null) return new Names(producer.getProducerName(), null);
        var point = points.selectOne(Wrappers.<ServicePointDO>lambdaQuery().eq(ServicePointDO::getId, pointId)
                .eq(ServicePointDO::getProducerId, producerId).eq(ServicePointDO::getTenantId, tenantId)
                .eq(ServicePointDO::getProjectId, projectId).eq(ServicePointDO::getStatus, 0));
        if (point == null) throw exception(BAD_REQUEST);
        return new Names(producer.getProducerName(), point.getPointName());
    }
}
