package cn.iocoder.yudao.module.sanitation.billing.service;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.base.api.WeighingReviewAttributionApi;
import cn.iocoder.yudao.module.sanitation.billing.dal.dataobject.BillingContractDO;
import cn.iocoder.yudao.module.sanitation.billing.dal.dataobject.BillingRuleDO;
import cn.iocoder.yudao.module.sanitation.billing.dal.mysql.BillingContractMapper;
import cn.iocoder.yudao.module.sanitation.billing.dal.mysql.BillingRuleMapper;
import cn.iocoder.yudao.module.sanitation.billing.dal.mysql.BillingRunMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static cn.iocoder.yudao.module.sanitation.billing.service.BillingCommandSupport.*;
import static cn.iocoder.yudao.module.sanitation.billing.service.BillingRules.*;

@Service
@RequiredArgsConstructor
public class BillingContractService {
    private static final Set<String> WASTE = Set.of("OTHER", "KITCHEN", "RECYCLABLE", "HAZARDOUS");

    private final BillingCommandSupport commands;
    private final ProjectAccessApi access;
    private final WeighingReviewAttributionApi names;
    private final BillingContractMapper contracts;
    private final BillingRuleMapper rules;
    private final BillingRunMapper runs;

    public record ContractInput(Command command, String code, String title, String producerId, String wasteType,
                                LocalDate validFrom, LocalDate validUntil, String evidenceRef) {}
    public record RuleInput(Command command, String code, Integer sourceType, String contractId, String producerId,
                            String wasteType, Integer pricingMode, String unitPrice, String monthlyAmount,
                            Integer deliveryRequired, LocalDate validFrom, LocalDate validUntil, String evidenceRef) {}

    public PageResult<BillingContractDO> contracts(long project, int page, int size) {
        access.requireProject(project);
        var result = contracts.selectPage(new Page<>(page, size), Wrappers.<BillingContractDO>lambdaQuery()
                .eq(BillingContractDO::getTenantId, access.requireTenant()).eq(BillingContractDO::getProjectId, project)
                .orderByAsc(BillingContractDO::getContractCode).orderByDesc(BillingContractDO::getRevision));
        return new PageResult<>(result.getRecords(), result.getTotal());
    }

    public PageResult<BillingRuleDO> rules(long project, int page, int size) {
        access.requireProject(project);
        var result = rules.selectPage(new Page<>(page, size), Wrappers.<BillingRuleDO>lambdaQuery()
                .eq(BillingRuleDO::getTenantId, access.requireTenant()).eq(BillingRuleDO::getProjectId, project)
                .orderByAsc(BillingRuleDO::getRuleCode).orderByDesc(BillingRuleDO::getRevision));
        return new PageResult<>(result.getRecords(), result.getTotal());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Result saveContract(ContractInput input, boolean replace) {
        validate(input.code(), input.wasteType(), input.validFrom(), input.validUntil(), input.evidenceRef());
        require(text(input.title(), 256));
        return commands.execute(input.command(), replace ? "CONTRACT_REPLACE" : "CONTRACT_SAVE", input, scope -> {
            long producer = id(input.producerId());
            var row = new BillingContractDO();
            row.setTenantId(scope.tenant()); row.setProjectId(scope.project()); row.setProducerId(producer);
            row.setProducerNameSnapshot(names.resolve(scope.tenant(), scope.project(), producer, null).producer());
            row.setContractCode(input.code()); row.setTitle(input.title()); row.setWasteType(input.wasteType());
            row.setValidFrom(input.validFrom()); row.setValidUntil(input.validUntil());
            row.setEvidenceRef(input.evidenceRef()); row.setReason(input.command().reason()); row.setRevision(1);
            var versions = contracts.selectList(Wrappers.<BillingContractDO>lambdaQuery()
                    .eq(BillingContractDO::getTenantId, scope.tenant()).eq(BillingContractDO::getProjectId, scope.project())
                    .eq(BillingContractDO::getContractCode, input.code()).orderByDesc(BillingContractDO::getRevision));
            Object before = null;
            if (replace) {
                require(!versions.isEmpty());
                var prev = versions.get(0);
                require(prev.getProducerId().equals(producer) && prev.getWasteType().equals(input.wasteType()));
                requireReplacement(input.command(), prev.getId(), prev.getRevision(), prev.getValidFrom(),
                        prev.getValidUntil(), input.validFrom());
                require(rules.selectCount(Wrappers.<BillingRuleDO>lambdaQuery()
                        .eq(BillingRuleDO::getTenantId, scope.tenant()).eq(BillingRuleDO::getProjectId, scope.project())
                        .eq(BillingRuleDO::getContractId, prev.getId()).gt(BillingRuleDO::getValidUntil, input.validFrom())) == 0);
                require(runs.confirmedContractCoverage(scope.tenant(), scope.project(), prev.getId(), input.validFrom()) == 0);
                before = commands.decode(commands.encode(prev, 65535));
                prev.setValidUntil(input.validFrom());
                contracts.updateById(prev);
                row.setRevision(Math.addExact(prev.getRevision(), 1));
            } else require(versions.isEmpty() && input.command().id() == null);
            contracts.insert(row);
            return new Change(result(row.getId(), row.getRevision()), before, row);
        });
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Result saveRule(RuleInput input, boolean replace) {
        validate(input.code(), input.wasteType(), input.validFrom(), input.validUntil(), input.evidenceRef());
        require(Set.of(0,1).contains(Objects.requireNonNullElse(input.sourceType(), -1))
                && Set.of(0,1).contains(Objects.requireNonNullElse(input.pricingMode(), -1))
                && Set.of(0,1).contains(Objects.requireNonNullElse(input.deliveryRequired(), -1)));
        return commands.execute(input.command(), replace ? "RULE_REPLACE" : "RULE_SAVE", input, scope -> {
            Long producer = input.producerId() == null ? null : id(input.producerId());
            Long contractId = input.contractId() == null ? null : id(input.contractId());
            if (input.sourceType() == 0) {
                require(contractId == null);
            } else {
                require(contractId != null && producer != null);
                var contract = contract(scope.tenant(), scope.project(), contractId);
                require(contract != null && producer.equals(contract.getProducerId())
                        && input.wasteType().equals(contract.getWasteType())
                        && !input.validFrom().isBefore(contract.getValidFrom())
                        && !input.validUntil().isAfter(contract.getValidUntil()));
            }
            var row = new BillingRuleDO();
            row.setTenantId(scope.tenant()); row.setProjectId(scope.project()); row.setRuleCode(input.code());
            row.setSourceType(input.sourceType()); row.setContractId(contractId); row.setProducerId(producer);
            if (producer != null) row.setProducerNameSnapshot(names.resolve(scope.tenant(), scope.project(), producer, null).producer());
            row.setWasteType(input.wasteType()); row.setPricingMode(input.pricingMode());
            row.setDeliveryRequired(input.deliveryRequired()); row.setValidFrom(input.validFrom()); row.setValidUntil(input.validUntil());
            row.setEvidenceRef(input.evidenceRef()); row.setReason(input.command().reason()); row.setRevision(1);
            try {
                if (input.pricingMode() == WEIGHT) {
                    require(input.monthlyAmount() == null);
                    row.setUnitPrice(decimal(input.unitPrice(), 18, 6, false));
                } else {
                    require(producer != null && input.unitPrice() == null && input.deliveryRequired() == 0
                            && input.validFrom().getDayOfMonth() == 1 && input.validUntil().getDayOfMonth() == 1);
                    row.setMonthlyAmount(decimal(input.monthlyAmount(), 18, 2, false));
                }
            } catch (IllegalArgumentException ex) {
                require(false);
            }
            var versions = rules.selectList(Wrappers.<BillingRuleDO>lambdaQuery()
                    .eq(BillingRuleDO::getTenantId, scope.tenant()).eq(BillingRuleDO::getProjectId, scope.project())
                    .eq(BillingRuleDO::getRuleCode, input.code()).orderByDesc(BillingRuleDO::getRevision));
            Object before = null;
            if (replace) {
                require(!versions.isEmpty());
                var prev = versions.get(0);
                require(Objects.equals(prev.getProducerId(), producer) && prev.getWasteType().equals(input.wasteType()));
                requireReplacement(input.command(), prev.getId(), prev.getRevision(), prev.getValidFrom(),
                        prev.getValidUntil(), input.validFrom());
                require(prev.getPricingMode() != FIXED || input.validFrom().getDayOfMonth() == 1);
                require(runs.confirmedRuleCoverage(scope.tenant(), scope.project(), prev.getId(), input.validFrom()) == 0);
                before = commands.decode(commands.encode(prev, 65535));
                prev.setValidUntil(input.validFrom());
                rules.updateById(prev);
                row.setRevision(Math.addExact(prev.getRevision(), 1));
            } else require(versions.isEmpty() && input.command().id() == null);
            var conflicts = Wrappers.<BillingRuleDO>lambdaQuery()
                    .eq(BillingRuleDO::getTenantId, scope.tenant()).eq(BillingRuleDO::getProjectId, scope.project())
                    .eq(BillingRuleDO::getWasteType, input.wasteType())
                    .lt(BillingRuleDO::getValidFrom, input.validUntil()).gt(BillingRuleDO::getValidUntil, input.validFrom());
            if (producer != null) conflicts.and(q -> q.isNull(BillingRuleDO::getProducerId).or().eq(BillingRuleDO::getProducerId, producer));
            require(rules.selectCount(conflicts) == 0);
            rules.insert(row);
            return new Change(result(row.getId(), row.getRevision()), before, row);
        });
    }

    List<BillingRuleDO> covering(long tenant, long project, LocalDate first, LocalDate last) {
        return rules.selectList(Wrappers.<BillingRuleDO>lambdaQuery()
                .eq(BillingRuleDO::getTenantId, tenant).eq(BillingRuleDO::getProjectId, project)
                .lt(BillingRuleDO::getValidFrom, last).gt(BillingRuleDO::getValidUntil, first)
                .orderByAsc(BillingRuleDO::getId));
    }

    Map<Long, BillingContractDO> contractsById(long tenant, long project, Collection<Long> sourceIds) {
        var ids = sourceIds.stream().distinct().toList();
        var result = new HashMap<Long, BillingContractDO>();
        for (int start = 0; start < ids.size(); start += 500) {
            var page = contracts.selectList(Wrappers.<BillingContractDO>lambdaQuery()
                    .eq(BillingContractDO::getTenantId, tenant).eq(BillingContractDO::getProjectId, project)
                    .in(BillingContractDO::getId, ids.subList(start, Math.min(start + 500, ids.size()))));
            for (var row : page) result.put(row.getId(), row);
        }
        return result;
    }

    BillingContractDO contract(long tenant, long project, long id) {
        return contracts.selectOne(Wrappers.<BillingContractDO>lambdaQuery()
                .eq(BillingContractDO::getTenantId, tenant).eq(BillingContractDO::getProjectId, project)
                .eq(BillingContractDO::getId, id));
    }

    private static void validate(String code, String waste, LocalDate from, LocalDate until, String evidence) {
        require(code != null && code.matches("[A-Z0-9][A-Z0-9_-]{0,63}")
                && waste != null && WASTE.contains(waste) && from != null && until != null
                && from.getYear() >= 1000 && until.getYear() <= 9999 && from.isBefore(until)
                && text(evidence, 512) && !evidence.contains("://"));
    }

    private static void requireReplacement(Command command, long oldId, int revision,
                                           LocalDate oldFrom, LocalDate oldUntil, LocalDate at) {
        require(id(command.id()) == oldId && Objects.equals(command.expectedVersion(), revision)
                && at.isAfter(LocalDate.now(SERVICE_ZONE)) && at.isAfter(oldFrom) && !at.isAfter(oldUntil));
    }

    private static Result result(long id, int revision) {
        return new Result(Long.toString(id), revision, null);
    }
}
