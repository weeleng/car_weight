package cn.iocoder.yudao.module.sanitation.base.service.rfidbinding;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;
import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.base.api.RfidAttributionApi.Identification;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.rfidbinding.vo.RfidBindingPageReqVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.rfidbinding.vo.RfidBindingSaveReqVO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.producer.ProducerDO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.project.ProjectDO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.rfidbinding.RfidBindingDO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.servicepoint.ServicePointDO;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.producer.ProducerMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.project.ProjectMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.rfidbinding.RfidBindingMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.servicepoint.ServicePointMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class RfidBindingServiceImpl implements RfidBindingService {
    private static final ErrorCode CONFLICT = new ErrorCode(409, "RFID 绑定已变化，请刷新历史记录");

    private final RfidBindingMapper bindings;
    private final ProjectMapper projects;
    private final ProducerMapper producers;
    private final ServicePointMapper points;
    private final ProjectAccessApi access;

    public RfidBindingServiceImpl(RfidBindingMapper bindings, ProjectMapper projects, ProducerMapper producers,
                                  ServicePointMapper points, ProjectAccessApi access) {
        this.bindings = bindings;
        this.projects = projects;
        this.producers = producers;
        this.points = points;
        this.access = access;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public long bind(RfidBindingSaveReqVO request, Identification identification) {
        access.requireAdministrator(request.projectId());
        long tenant = access.requireTenant();
        var latest = latest(tenant, request, identification);
        long fromProject = latest == null ? request.projectId() : latest.getProjectId();
        lockProjects(tenant, fromProject, request.projectId());
        checkProducer(tenant, request);
        var at = projects.databaseTime();
        if (latest != null) {
            if (latest.getValidTo() == null) {
                close(tenant, latest, at);
            } else if (at.isBefore(latest.getValidTo())) {
                throw exception(CONFLICT);
            }
        }
        var next = new RfidBindingDO();
        next.setTenantId(tenant);
        next.setProjectId(request.projectId());
        next.setIdentificationType(identification.type());
        next.setIdentificationNamespace(identification.namespace());
        next.setIdentificationValue(identification.value());
        next.setProducerId(request.producerId());
        next.setServicePointId(request.servicePointId());
        next.setCapacityLiter(request.capacityLiter() == null ? 120 : request.capacityLiter());
        next.setVersion(Math.addExact(request.expectedVersion(), 1));
        next.setValidFrom(at);
        next.setRemark(request.remark());
        try {
            bindings.insert(next);
        } catch (DuplicateKeyException conflict) {
            throw exception(CONFLICT);
        }
        return next.getId();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void unbind(RfidBindingSaveReqVO request, Identification identification) {
        access.requireAdministrator(request.projectId());
        long tenant = access.requireTenant();
        var latest = latest(tenant, request, identification);
        if (latest == null || !latest.getProjectId().equals(request.projectId()) || latest.getValidTo() != null) {
            throw exception(CONFLICT);
        }
        lockProjects(tenant, request.projectId(), request.projectId());
        close(tenant, latest, projects.databaseTime());
    }

    private RfidBindingDO latest(long tenant, RfidBindingSaveReqVO req, Identification key) {
        var latest = bindings.lockLatest(tenant, key.type(), key.namespace(), key.value());
        if (latest != null) access.requireAdministrator(latest.getProjectId());
        if (req.expectedVersion() != (latest == null ? 0L : latest.getVersion())) throw exception(CONFLICT);
        return latest;
    }

    private void lockProjects(long tenant, long first, long second) {
        LongStream.of(first, second).distinct().sorted().forEach(id -> {
            if (projects.lock(id, tenant) == null) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
            access.requireAdministrator(id);
        });
    }

    private void checkProducer(long tenant, RfidBindingSaveReqVO req) {
        if (req.producerId() == null || req.capacityLiter() != null && req.capacityLiter() <= 0) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        if (producers.selectCount(Wrappers.<ProducerDO>lambdaQuery()
                .eq(ProducerDO::getTenantId, tenant).eq(ProducerDO::getProjectId, req.projectId())
                .eq(ProducerDO::getId, req.producerId()).eq(ProducerDO::getStatus, 0)) != 1L) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        if (req.servicePointId() != null && points.selectCount(Wrappers.<ServicePointDO>lambdaQuery()
                .eq(ServicePointDO::getTenantId, tenant).eq(ServicePointDO::getProjectId, req.projectId())
                .eq(ServicePointDO::getProducerId, req.producerId()).eq(ServicePointDO::getId, req.servicePointId())
                .eq(ServicePointDO::getStatus, 0)) != 1L) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
    }

    private void close(long tenant, RfidBindingDO latest, LocalDateTime at) {
        if (!at.isAfter(latest.getValidFrom()) || bindings.update(null, Wrappers.<RfidBindingDO>lambdaUpdate()
                .eq(RfidBindingDO::getTenantId, tenant).eq(RfidBindingDO::getId, latest.getId())
                .isNull(RfidBindingDO::getValidTo).set(RfidBindingDO::getValidTo, at)
                .set(RfidBindingDO::getUpdater, String.valueOf(cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils.getLoginUserId()))) != 1) {
            throw exception(CONFLICT);
        }
    }

    @Override
    public PageResult<RfidBindingDO> page(RfidBindingPageReqVO req, Identification key, boolean current) {
        var scope = access.currentScope().orElseThrow(() -> exception(GlobalErrorCodeConstants.FORBIDDEN));
        if (scope.projects().isEmpty()) return PageResult.empty();
        LambdaQueryWrapper<RfidBindingDO> query = Wrappers.<RfidBindingDO>lambdaQuery()
                .eq(RfidBindingDO::getTenantId, scope.tenantId()).in(RfidBindingDO::getProjectId, scope.projects())
                .eq(req.getProjectId() != null, RfidBindingDO::getProjectId, req.getProjectId())
                .isNull(current, RfidBindingDO::getValidTo);
        if (key != null) {
            query.eq(RfidBindingDO::getIdentificationType, key.type())
                    .eq(RfidBindingDO::getIdentificationNamespace, key.namespace())
                    .eq(RfidBindingDO::getIdentificationValue, key.value());
        }
        return bindings.selectPage(req, query.orderByDesc(RfidBindingDO::getValidFrom, RfidBindingDO::getId));
    }

    @Override
    public PageResult<BindingView> pageView(RfidBindingPageReqVO req, Identification key, boolean current) {
        var page = page(req, key, current);
        if (page.getList().isEmpty()) {
            return new PageResult<>(List.of(), page.getTotal());
        }
        long tenant = access.requireTenant();
        Set<Long> projectIds = page.getList().stream().map(RfidBindingDO::getProjectId).collect(Collectors.toSet());
        Set<Long> producerIds = page.getList().stream().map(RfidBindingDO::getProducerId).collect(Collectors.toSet());
        Set<Long> pointIds = page.getList().stream().map(RfidBindingDO::getServicePointId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, ProjectDO> projectMap = projects.selectList(Wrappers.<ProjectDO>lambdaQuery()
                        .eq(ProjectDO::getTenantId, tenant).in(ProjectDO::getId, projectIds))
                .stream().collect(Collectors.toMap(ProjectDO::getId, Function.identity()));
        Map<Long, ProducerDO> producerMap = producers.selectList(Wrappers.<ProducerDO>lambdaQuery()
                        .eq(ProducerDO::getTenantId, tenant).in(ProducerDO::getId, producerIds))
                .stream().collect(Collectors.toMap(ProducerDO::getId, Function.identity()));
        Map<Long, ServicePointDO> pointMap = pointIds.isEmpty() ? Map.of() : points.selectList(
                        Wrappers.<ServicePointDO>lambdaQuery().eq(ServicePointDO::getTenantId, tenant)
                                .in(ServicePointDO::getId, pointIds))
                .stream().collect(Collectors.toMap(ServicePointDO::getId, Function.identity()));
        List<BindingView> list = page.getList().stream().map(row -> new BindingView(row,
                projectMap.containsKey(row.getProjectId()) ? projectMap.get(row.getProjectId()).getProjectName() : null,
                producerMap.containsKey(row.getProducerId()) ? producerMap.get(row.getProducerId()).getProducerName() : null,
                row.getServicePointId() != null && pointMap.containsKey(row.getServicePointId())
                        ? pointMap.get(row.getServicePointId()).getPointName() : null)).toList();
        return new PageResult<>(list, page.getTotal());
    }
}
