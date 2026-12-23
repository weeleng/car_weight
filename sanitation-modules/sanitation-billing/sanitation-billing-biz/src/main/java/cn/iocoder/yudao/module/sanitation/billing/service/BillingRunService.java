package cn.iocoder.yudao.module.sanitation.billing.service;

import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.billing.dal.dataobject.*;
import cn.iocoder.yudao.module.sanitation.billing.dal.mysql.*;
import cn.iocoder.yudao.module.sanitation.operation.api.BillingSourceApi;
import cn.iocoder.yudao.module.sanitation.operation.api.BillingSourceApi.Header;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.module.sanitation.billing.service.BillingCommandSupport.*;
import static cn.iocoder.yudao.module.sanitation.billing.service.BillingRules.*;

@Service
@RequiredArgsConstructor
public class BillingRunService {
    private final ProjectAccessApi access;
    private final BillingSourceApi source;
    private final BillingCommandSupport commands;
    private final BillingContractService configs;
    private final BillingRunMapper runs;
    private final BillingClaimMapper claims;
    private final BillingBillMapper bills;
    private final BillingLineMapper lines;
    private final BillingBasisMapper bases;
    private final BillingCommandMapper clock;

    public record Generation(Command command, String month, int runType, boolean acknowledgeBlocked) {}
    public record Block(String weighingId, String reason) {}
    public record Preview(String digest, String amount, int qualified, int excluded, int totalBlocked,
                          List<Block> blocked, int producers, int basisCount, int previouslyClaimed) {}

    private record Item(String key, long parent, long detail, long producer, String name, BigDecimal weight,
                        BillingRuleDO rule, String snapshot) {}
    private record Parent(Header source, String snapshot) {}
    private record Group(long producer, long rule) {}
    private record Sum(BigDecimal kg, BigDecimal amount) {}
    private record Charge(List<Item> items, BigDecimal weight, BigDecimal amount, Sum prior, String ruleSnapshot) {}
    private record Plan(Preview preview, Map<Long, Parent> parents, List<Charge> charges, List<Block> blocked) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Preview preview(long project, YearMonth month, int type, int page, int size, Long draft) {
        long tenant = access.requireTenant();
        access.requireProject(project);
        if (draft != null) {
            var run = run(tenant, project, draft, false);
            require(run.getStatus() == DRAFT && run.getRunType() == type
                    && run.getServiceMonth().equals(month.atDay(1)));
        }
        var plan = plan(tenant, project, month, type, draft);
        var p = plan.preview();
        return new Preview(p.digest(), p.amount(), p.qualified(), p.excluded(), p.totalBlocked(),
                plan.blocked().stream().skip((long) (page - 1) * size).limit(size).toList(),
                p.producers(), p.basisCount(), p.previouslyClaimed());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Result generate(Generation input) {
        require(input.runType() == NORMAL || input.runType() == SUPPLEMENT);
        YearMonth month = month(input.month());
        return commands.execute(input.command(), "RUN_GENERATE", input, scope -> {
            require(input.command().id() == null);
            var existing = monthRuns(scope.tenant(), scope.project(), month);
            require(existing.stream().noneMatch(x -> x.getStatus() == DRAFT));
            boolean ordinary = existing.stream().anyMatch(x -> x.getStatus() == CONFIRMED && x.getRunType() == NORMAL);
            require(ordinary == (input.runType() == SUPPLEMENT));
            var plan = plan(scope.tenant(), scope.project(), month, input.runType(), null);
            require(plan.preview().digest().equals(input.command().expectedDigest()) && !plan.charges().isEmpty());
            require(plan.blocked().isEmpty() || input.acknowledgeBlocked());
            var run = createRun(scope, input.command(), month, input.runType(), plan.preview().digest(),
                    commands.encode(plan.blocked(), 8 * 1024 * 1024));
            writePlan(scope, run, plan);
            return new Change(result(run), null, result(run));
        });
    }

    public record Adjustment(Command command, String originalLineId, String reference, String amount,
                             String evidence, String currentSourceReference, String expectedBalance) {}
    public record AdjustmentPreview(String digest, String balance, String originalAmount, String serviceMonth,
                                    String originalUnitPrice, String estimatedDifference) {}
    private record Original(BillingLineDO line, BillingBillDO bill, BillingRunDO run, AdjustmentPreview preview) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public AdjustmentPreview adjustmentPreview(long project, long originalLine, String weightDifference) {
        access.requireAdministrator(project);
        var original = original(access.requireTenant(), project, originalLine);
        var p = original.preview();
        if (weightDifference == null || weightDifference.isBlank()) return p;
        require(original.line().getUnitPrice() != null);
        try {
            var delta = decimal(weightDifference, 18, 3, true);
            var amount = bounded(delta.multiply(original.line().getUnitPrice())
                    .setScale(2, java.math.RoundingMode.HALF_UP), 18, 2);
            return new AdjustmentPreview(p.digest(), p.balance(), p.originalAmount(), p.serviceMonth(),
                    p.originalUnitPrice(), amount.toPlainString());
        } catch (IllegalArgumentException invalid) {
            require(false);
            throw invalid;
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Result adjust(Adjustment input) {
        require(text(input.reference(), 128) && text(input.evidence(), 512) && !input.evidence().contains("://")
                && text(input.currentSourceReference(), 512) && !input.currentSourceReference().contains("://"));
        BigDecimal signed;
        try {
            signed = decimal(input.amount(), 18, 2, true);
        } catch (IllegalArgumentException invalid) {
            require(false);
            throw invalid;
        }
        require(signed.signum() != 0);
        return commands.execute(input.command(), "RUN_ADJUST", input, scope -> {
            var original = original(scope.tenant(), scope.project(), id(input.originalLineId()));
            require(original.preview().digest().equals(input.command().expectedDigest())
                    && original.preview().balance().equals(input.expectedBalance()) && input.command().id() == null);
            require(bounded(new BigDecimal(original.preview().balance()).add(signed), 18, 2).signum() >= 0);
            var month = YearMonth.from(original.run().getServiceMonth());
            require(monthRuns(scope.tenant(), scope.project(), month).stream().noneMatch(r -> r.getStatus() == DRAFT));
            require(lines.selectCount(Wrappers.<BillingLineDO>lambdaQuery()
                    .eq(BillingLineDO::getTenantId, scope.tenant()).eq(BillingLineDO::getProjectId, scope.project())
                    .eq(BillingLineDO::getOriginalLineId, original.line().getId())
                    .eq(BillingLineDO::getAdjustmentRef, input.reference()).eq(BillingLineDO::getAdjustmentActive, 1)) == 0);
            var snapshot = Map.of("original", original.line().getId().toString(), "reference", input.reference(),
                    "amount", signed.toPlainString(), "evidence", input.evidence(),
                    "sourceReference", input.currentSourceReference(), "startingBalance", original.preview().balance());
            var run = createRun(scope, input.command(), month, ADJUSTMENT, original.preview().digest(),
                    commands.encode(snapshot, 65535));
            var bill = new BillingBillDO();
            bill.setTenantId(scope.tenant()); bill.setProjectId(scope.project()); bill.setRunId(run.getId());
            bill.setProducerId(original.bill().getProducerId());
            bill.setProducerNameSnapshot(original.bill().getProducerNameSnapshot()); bill.setAmount(signed);
            bills.insert(bill);
            var line = new BillingLineDO();
            line.setTenantId(scope.tenant()); line.setProjectId(scope.project()); line.setBillId(bill.getId());
            line.setRuleId(original.line().getRuleId()); line.setWasteType(original.line().getWasteType());
            line.setLineType(ADJUSTMENT); line.setAmount(signed); line.setOriginalLineId(original.line().getId());
            line.setAdjustmentRef(input.reference()); line.setAdjustmentActive(1); line.setReason(input.command().reason());
            line.setRuleSnapshot(commands.encode(Map.of("reference", snapshot, "originalRule",
                    commands.decode(original.line().getRuleSnapshot())), 65535));
            lines.insert(line);
            return new Change(result(run), null, snapshot);
        });
    }

    private Original original(long tenant, long project, long originalId) {
        var line = lines.selectOne(Wrappers.<BillingLineDO>lambdaQuery().eq(BillingLineDO::getTenantId, tenant)
                .eq(BillingLineDO::getProjectId, project).eq(BillingLineDO::getId, originalId));
        require(line != null && line.getLineType() != ADJUSTMENT);
        var bill = bills.selectOne(Wrappers.<BillingBillDO>lambdaQuery().eq(BillingBillDO::getTenantId, tenant)
                .eq(BillingBillDO::getProjectId, project).eq(BillingBillDO::getId, line.getBillId()));
        require(bill != null);
        var run = run(tenant, project, bill.getRunId(), false);
        require(run.getStatus() == CONFIRMED && run.getRunType() != ADJUSTMENT);
        var claimIds = bases.selectList(Wrappers.<BillingBasisDO>lambdaQuery().eq(BillingBasisDO::getTenantId, tenant)
                .eq(BillingBasisDO::getProjectId, project).eq(BillingBasisDO::getLineId, originalId))
                .stream().map(BillingBasisDO::getClaimId).filter(Objects::nonNull).distinct().sorted().toList();
        var sourceState = new ArrayList<Object>();
        for (int i = 0; i < claimIds.size(); i += 500) {
            var occupied = claims.selectList(Wrappers.<BillingClaimDO>lambdaQuery().eq(BillingClaimDO::getTenantId, tenant)
                    .eq(BillingClaimDO::getProjectId, project)
                    .in(BillingClaimDO::getId, claimIds.subList(i, Math.min(i + 500, claimIds.size()))));
            var ids = occupied.stream().map(BillingClaimDO::getWeighingId).toList();
            var current = source.readClaims(tenant, project, ids);
            require(current.size() == ids.size());
            for (var w : current) {
                require(Objects.equals(w.wasteType(), line.getWasteType()));
                var originalClaim = occupied.stream().filter(c -> c.getWeighingId() == w.weighingId()).findFirst().orElseThrow();
                var originalProducers = new HashMap<Long, Long>();
                for (var allocation : commands.decode(originalClaim.getSourceSnapshot()).get("allocations")) {
                    var saved = allocation.get("source");
                    long producer = id(saved.get("producerId").asText());
                    for (var detail : saved.get("details")) originalProducers.put(id(detail.get("id").asText()), producer);
                }
                require(w.details().size() == originalProducers.size() && w.details().stream()
                        .allMatch(d -> originalProducers.containsKey(d.id())
                                && (d.producerId() == null || d.producerId().equals(originalProducers.get(d.id())))));
                sourceState.add(Arrays.asList(Long.toString(w.weighingId()), Objects.toString(w.reviewId(), null),
                        w.reviewRevision(), w.decision(), deliverySnapshot(w)));
            }
        }
        var adjustments = lines.confirmedAdjustments(tenant, project, originalId);
        BigDecimal balance = bounded(line.getAmount().add(adjustments.stream().map(BillingLineMapper.Adjusted::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)), 18, 2);
        require(balance.signum() >= 0);
        var digest = hash(commands.encode(List.of(Long.toString(tenant), Long.toString(project), Long.toString(originalId),
                line.getRuleSnapshot(), balance.toPlainString(), sourceState, adjustments.stream().map(a ->
                        List.of(Long.toString(a.id()), a.amount().toPlainString())).toList()), 8 * 1024 * 1024));
        return new Original(line, bill, run, new AdjustmentPreview(digest, balance.toPlainString(),
                line.getAmount().toPlainString(), YearMonth.from(run.getServiceMonth()).toString(),
                line.getUnitPrice() == null ? null : line.getUnitPrice().toPlainString(), null));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Result transition(Command input, boolean confirm) {
        return commands.execute(input, confirm ? "RUN_CONFIRM" : "RUN_VOID", null, scope -> {
            var run = run(scope.tenant(), scope.project(), id(input.id()), true);
            require(run.getStatus() == DRAFT && Objects.equals(input.expectedVersion(), run.getVersion())
                    && run.getBasisSha256().equals(input.expectedDigest()));
            if (confirm) {
                if (run.getRunType() == ADJUSTMENT) {
                    var snapshot = commands.decode(run.getBlockSummary());
                    var original = original(scope.tenant(), scope.project(), id(snapshot.get("original").asText()));
                    require(original.preview().digest().equals(run.getBasisSha256())
                            && new BigDecimal(original.preview().balance()).add(new BigDecimal(snapshot.get("amount").asText())).signum() >= 0);
                } else {
                    var current = plan(scope.tenant(), scope.project(), YearMonth.from(run.getServiceMonth()),
                            run.getRunType(), run.getId());
                    require(current.preview().digest().equals(run.getBasisSha256()));
                }
            }
            int status = confirm ? CONFIRMED : VOID;
            var claimRows = claims.selectList(Wrappers.<BillingClaimDO>lambdaQuery()
                    .eq(BillingClaimDO::getTenantId, scope.tenant()).eq(BillingClaimDO::getProjectId, scope.project())
                    .eq(BillingClaimDO::getRunId, run.getId()).orderByAsc(BillingClaimDO::getId));
            for (var claim : claimRows) {
                claims.update(null, Wrappers.<BillingClaimDO>lambdaUpdate().eq(BillingClaimDO::getId, claim.getId())
                        .set(BillingClaimDO::getStatus, status).set(BillingClaimDO::getActiveMarker, confirm ? 1 : null));
            }
            var billIds = bills.selectList(Wrappers.<BillingBillDO>lambdaQuery()
                    .eq(BillingBillDO::getTenantId, scope.tenant()).eq(BillingBillDO::getProjectId, scope.project())
                    .eq(BillingBillDO::getRunId, run.getId())).stream().map(BillingBillDO::getId).toList();
            require(!billIds.isEmpty());
            var lineIds = lines.selectList(Wrappers.<BillingLineDO>lambdaQuery()
                    .eq(BillingLineDO::getTenantId, scope.tenant()).eq(BillingLineDO::getProjectId, scope.project())
                    .in(BillingLineDO::getBillId, billIds)).stream().map(BillingLineDO::getId).toList();
            require(!lineIds.isEmpty());
            for (int start = 0; start < lineIds.size(); start += 500) {
                var ids = lineIds.subList(start, Math.min(start + 500, lineIds.size()));
                bases.update(null, Wrappers.<BillingBasisDO>lambdaUpdate()
                        .eq(BillingBasisDO::getTenantId, scope.tenant()).eq(BillingBasisDO::getProjectId, scope.project())
                        .in(BillingBasisDO::getLineId, ids).set(BillingBasisDO::getStatus, status)
                        .set(BillingBasisDO::getActiveMarker, confirm ? 1 : null));
                if (!confirm && run.getRunType() == ADJUSTMENT)
                    lines.update(null, Wrappers.<BillingLineDO>lambdaUpdate().in(BillingLineDO::getId, ids)
                            .eq(BillingLineDO::getTenantId, scope.tenant()).eq(BillingLineDO::getProjectId, scope.project())
                            .set(BillingLineDO::getAdjustmentActive, null));
            }
            var before = result(run);
            int version = Math.addExact(run.getVersion(), 1);
            runs.update(null, Wrappers.<BillingRunDO>lambdaUpdate().eq(BillingRunDO::getId, run.getId())
                    .set(BillingRunDO::getStatus, status).set(BillingRunDO::getDraftMarker, null)
                    .set(BillingRunDO::getVersion, version)
                    .set(BillingRunDO::getConfirmedBy, confirm ? scope.actor() : null)
                    .set(BillingRunDO::getConfirmedAt, confirm ? clock.databaseTime() : null));
            run.setStatus(status); run.setVersion(version);
            return new Change(result(run), before, Map.of("result", result(run), "status", status));
        });
    }

    List<BillingRunDO> monthRuns(long tenant, long project, YearMonth month) {
        return runs.selectList(Wrappers.<BillingRunDO>lambdaQuery().eq(BillingRunDO::getTenantId, tenant)
                .eq(BillingRunDO::getProjectId, project).eq(BillingRunDO::getServiceMonth, month.atDay(1))
                .orderByAsc(BillingRunDO::getId));
    }

    BillingRunDO run(long tenant, long project, long id, boolean lock) {
        var row = runs.selectOne(Wrappers.<BillingRunDO>lambdaQuery().eq(BillingRunDO::getTenantId, tenant)
                .eq(BillingRunDO::getProjectId, project).eq(BillingRunDO::getId, id)
                .last(lock, "FOR UPDATE"));
        require(row != null);
        return row;
    }

    private Plan plan(long tenant, long project, YearMonth month, int type, Long ownDraft) {
        require(type == NORMAL || type == SUPPLEMENT);
        require(month.isBefore(YearMonth.from(clock.databaseTime().atOffset(ZoneOffset.UTC).atZoneSameInstant(SERVICE_ZONE))));
        var first = month.atDay(1);
        var last = month.plusMonths(1).atDay(1);
        var configured = configs.covering(tenant, project, first, last);
        var byWaste = configured.stream().collect(Collectors.groupingBy(BillingRuleDO::getWasteType));
        var parents = new LinkedHashMap<Long, Parent>();
        var items = new ArrayList<Item>();
        var blocked = new ArrayList<Block>();
        var claimSnapshot = new ArrayList<Object>();
        var riskSnapshot = new ArrayList<Object>();
        var fixedSources = new ArrayList<Object>();
        int excluded = 0;
        int claimed = 0;
        int qualified = 0;
        var sourceRows = source.listScope(tenant, project, utcStart(month), utcStart(month.plusMonths(1)), 10001);
        require(sourceRows.size() <= 10000);
        Map<Long, BillingClaimDO> existing = activeClaims(tenant, project, sourceRows, ownDraft);
        var contractCache = configs.contractsById(tenant, project, configured.stream().map(BillingRuleDO::getContractId)
                .filter(Objects::nonNull).toList());
        for (Header header : sourceRows) {
            var active = existing.get(header.weighingId());
            if (active != null) {
                claimed++;
                claimSnapshot.add(List.of(Long.toString(active.getId()), active.getSourceSha256(),
                        Objects.toString(header.reviewId(), ""), Objects.toString(header.delivery(), "")));
                if (!Objects.equals(header.reviewId(), active.getReviewId())
                        || !Objects.equals(commands.decode(active.getSourceSnapshot()).get("delivery"),
                                commands.decode(commands.encode(deliverySnapshot(header), 2048))))
                    blocked.add(new Block(Long.toString(header.weighingId()), "ALREADY_BILLED_SOURCE_CHANGED"));
                continue;
            }
            var eligibility = classify(header);
            if (eligibility.exclusion() != null) {
                riskSnapshot.add(sourceFingerprint(header));
                if (eligibility.blocked()) blocked.add(new Block(Long.toString(header.weighingId()), eligibility.exclusion()));
                else excluded++;
                continue;
            }
            LocalDate occurred = header.occurredAt().atOffset(ZoneOffset.UTC).atZoneSameInstant(SERVICE_ZONE).toLocalDate();
            var allocated = new ArrayList<Item>();
            var selected = new ArrayList<Object>();
            String failure = null;
            for (var part : eligibility.allocations()) {
                var matching = byWaste.getOrDefault(header.wasteType(), List.of()).stream()
                        .filter(rule -> (rule.getProducerId() == null || rule.getProducerId().equals(part.producerId()))
                                && !occurred.isBefore(rule.getValidFrom()) && occurred.isBefore(rule.getValidUntil())).toList();
                if (matching.size() != 1) { failure = matching.isEmpty() ? "NO_RULE" : "RULE_CONFLICT"; break; }
                var rule = matching.get(0);
                var contract = contractCache.get(rule.getContractId());
                if (rule.getContractId() != null && !validContract(rule, contract)) { failure = "INVALID_CONTRACT"; break; }
                if (rule.getPricingMode() == FIXED && (rule.getValidFrom().isAfter(first) || rule.getValidUntil().isBefore(last))) {
                    failure = "PARTIAL_FIXED_MONTH"; break;
                }
                if (rule.getDeliveryRequired() == 1 && header.delivery() == null) { failure = "DELIVERY_REQUIRED"; break; }
                var fact = Map.of("source", allocationSnapshot(part), "rule", ruleSnapshot(rule, contract));
                selected.add(fact);
                if (rule.getPricingMode() == WEIGHT) allocated.add(new Item(
                        "W:" + header.weighingId() + ":" + part.detailId(), header.weighingId(), part.detailId(),
                        part.producerId(), part.producer(), part.weight(), rule, commands.encode(fact, 65535)));
            }
            if (failure != null) {
                riskSnapshot.add(sourceFingerprint(header));
                blocked.add(new Block(Long.toString(header.weighingId()), failure));
                continue;
            }
            qualified++;
            if (!allocated.isEmpty()) {
                var snapshot = new TreeMap<String, Object>();
                snapshot.put("weighingId", Long.toString(header.weighingId()));
                snapshot.put("occurredAt", header.occurredAt().toInstant(ZoneOffset.UTC).toString());
                snapshot.put("waste", header.wasteType());
                snapshot.put("reviewId", Long.toString(header.reviewId()));
                snapshot.put("reviewRevision", header.reviewRevision());
                snapshot.put("reviewedWeight", header.reviewedWeight().toPlainString());
                snapshot.put("delivery", deliverySnapshot(header));
                snapshot.put("allocations", selected);
                parents.put(header.weighingId(), new Parent(header, commands.encode(snapshot, 8 * 1024 * 1024)));
                items.addAll(allocated);
            } else {
                fixedSources.add(List.of(sourceFingerprint(header), selected));
            }
        }

        var occupiedFixed = bases.activeFixedKeys(tenant, project, first, ownDraft);
        for (var rule : configured) {
            if (rule.getPricingMode() != FIXED) continue;
            var contract = contractCache.get(rule.getContractId());
            if (rule.getValidFrom().isAfter(first) || rule.getValidUntil().isBefore(last)
                    || rule.getContractId() != null && !validContract(rule, contract)) {
                blocked.add(new Block(null, "PARTIAL_FIXED_MONTH_RULE_" + rule.getId()));
                continue;
            }
            String key = "F:" + rule.getProducerId() + ":" + rule.getWasteType() + ":" + month;
            if (!occupiedFixed.contains(key)) items.add(new Item(key, 0, 0, rule.getProducerId(),
                    rule.getProducerNameSnapshot(), null, rule, commands.encode(ruleSnapshot(rule, contract), 65535)));
        }
        require(items.size() <= 20000);
        int producers = (int) items.stream().map(Item::producer).distinct().count();
        require(producers <= 300);
        var previous = lines.confirmedTotals(tenant, project, first).stream().collect(Collectors.toMap(
                row -> new Group(row.producerId(), row.ruleId()), row -> new Sum(row.kg(), row.amount())));
        var grouped = items.stream().collect(Collectors.groupingBy(x -> new Group(x.producer(), x.rule().getId()),
                () -> new TreeMap<>(Comparator.comparingLong(Group::producer).thenComparingLong(Group::rule)), Collectors.toList()));
        var charges = new ArrayList<Charge>();
        BigDecimal amount = BigDecimal.ZERO.setScale(2);
        for (var entry : grouped.entrySet()) {
            var sources = entry.getValue();
            var rule = sources.get(0).rule();
            Sum prior = previous.getOrDefault(entry.getKey(), new Sum(BigDecimal.ZERO, BigDecimal.ZERO));
            BigDecimal kg = rule.getPricingMode() == FIXED ? null : bounded(
                    sources.stream().map(Item::weight).reduce(BigDecimal.ZERO, BigDecimal::add), 18, 3);
            BigDecimal charge = kg == null ? rule.getMonthlyAmount() : incremental(prior.kg(), prior.amount(), kg, rule.getUnitPrice());
            var snap = new TreeMap<>(ruleSnapshot(rule, contractCache.get(rule.getContractId())));
            snap.put("previousKg", prior.kg().toPlainString());
            snap.put("previousAmount", prior.amount().toPlainString());
            snap.put("incrementalKg", kg == null ? null : kg.toPlainString());
            snap.put("incrementalAmount", charge.toPlainString());
            charges.add(new Charge(sources, kg, charge, prior, commands.encode(snap, 65535)));
            amount = bounded(amount.add(charge), 18, 2);
        }
        var digestParts = List.of(Long.toString(tenant), Long.toString(project), month.toString(), type,
                parents.values().stream().map(Parent::snapshot).toList(), blocked, excluded, claimed, claimSnapshot,
                occupiedFixed, riskSnapshot, fixedSources, configured.stream().map(rule -> ruleSnapshot(rule, contractCache.get(rule.getContractId()))).toList(),
                charges.stream().map(x -> List.of(x.ruleSnapshot(), x.items().stream().map(Item::key).sorted().toList())).toList());
        String digest = hash(commands.encode(digestParts, 8 * 1024 * 1024));
        return new Plan(new Preview(digest, amount.toPlainString(), qualified, excluded, blocked.size(),
                List.of(), producers, items.size(), claimed), parents, charges, blocked);
    }

    private Map<Long, BillingClaimDO> activeClaims(long tenant, long project, List<Header> rows, Long own) {
        var ids = rows.stream().map(Header::weighingId).toList();
        var result = new HashMap<Long, BillingClaimDO>();
        for (int i = 0; i < ids.size(); i += 500) {
            var page = claims.selectList(Wrappers.<BillingClaimDO>lambdaQuery().eq(BillingClaimDO::getTenantId, tenant)
                    .eq(BillingClaimDO::getProjectId, project).eq(BillingClaimDO::getActiveMarker, 1)
                    .ne(own != null, BillingClaimDO::getRunId, own)
                    .in(BillingClaimDO::getWeighingId, ids.subList(i, Math.min(i + 500, ids.size()))));
            for (var row : page) result.put(row.getWeighingId(), row);
        }
        return result;
    }

    private static boolean validContract(BillingRuleDO rule, BillingContractDO contract) {
        return contract != null && Objects.equals(rule.getProducerId(), contract.getProducerId())
                && rule.getWasteType().equals(contract.getWasteType())
                && !rule.getValidFrom().isBefore(contract.getValidFrom()) && !rule.getValidUntil().isAfter(contract.getValidUntil());
    }

    private static Map<String, Object> ruleSnapshot(BillingRuleDO rule, BillingContractDO contract) {
        var value = new TreeMap<String, Object>();
        value.put("id", rule.getId().toString()); value.put("code", rule.getRuleCode()); value.put("revision", rule.getRevision());
        value.put("from", rule.getValidFrom().toString()); value.put("until", rule.getValidUntil().toString());
        value.put("producer", Objects.toString(rule.getProducerId(), null));
        value.put("waste", rule.getWasteType()); value.put("deliveryRequired", rule.getDeliveryRequired());
        value.put("pricingMode", rule.getPricingMode()); value.put("sourceType", rule.getSourceType());
        value.put("unitPrice", rule.getUnitPrice() == null ? null : rule.getUnitPrice().toPlainString());
        value.put("monthlyAmount", rule.getMonthlyAmount() == null ? null : rule.getMonthlyAmount().toPlainString());
        value.put("evidence", rule.getEvidenceRef());
        value.put("contract", contract == null ? null : Map.of("id", contract.getId().toString(), "code",
                contract.getContractCode(), "revision", contract.getRevision(), "from", contract.getValidFrom().toString(),
                "until", contract.getValidUntil().toString(), "evidence", contract.getEvidenceRef()));
        return value;
    }

    private static Object sourceFingerprint(Header h) {
        return Arrays.asList(Long.toString(h.weighingId()),
                h.occurredAt() == null ? null : h.occurredAt().toInstant(ZoneOffset.UTC).toString(),
                h.receivedAt() == null ? null : h.receivedAt().toInstant(ZoneOffset.UTC).toString(), h.timeQuality(),
                h.trustedVehicle(), h.wasteType(), h.mode(), Objects.toString(h.reviewId(), null), h.reviewRevision(),
                h.decision(), h.reviewedWeight() == null ? null : h.reviewedWeight().toPlainString(),
                h.reviewDetailCount(), deliverySnapshot(h), h.details().stream().map(d -> Arrays.asList(
                        Long.toString(d.id()), d.detailNo(), d.reviewedDetailNo(),
                        d.reviewedWeight() == null ? null : d.reviewedWeight().toPlainString(), d.attributionState(),
                        Objects.toString(d.producerId(), null), d.producerName(), Objects.toString(d.servicePointId(), null),
                        d.servicePointName())).toList());
    }

    private static Object deliverySnapshot(Header header) {
        var delivery = header.delivery();
        return delivery == null ? null : Map.of("id", Long.toString(delivery.id()),
                "revisionId", Long.toString(delivery.revisionId()), "basis", delivery.basisDigest());
    }

    private static Map<String, Object> allocationSnapshot(Allocation a) {
        var sources = a.sources().stream().map(detail -> {
            var d = new TreeMap<String, Object>();
            d.put("id", Long.toString(detail.id()));
            d.put("servicePointId", Objects.toString(detail.servicePointId(), null));
            d.put("servicePoint", detail.servicePointName());
            return d;
        }).toList();
        return Map.of("id", Long.toString(a.detailId()), "producerId", Long.toString(a.producerId()),
                "producer", a.producer(), "kg", a.weight().toPlainString(), "details", sources);
    }

    BillingRunDO createRun(Scope s, Command command, YearMonth month, int type, String digest, String summary) {
        var run = new BillingRunDO();
        run.setTenantId(s.tenant()); run.setProjectId(s.project()); run.setServiceMonth(month.atDay(1));
        run.setActorUserId(s.actor()); run.setReason(command.reason()); run.setRunType(type);
        run.setStatus(DRAFT); run.setVersion(1); run.setDraftMarker(1); run.setBasisSha256(digest); run.setBlockSummary(summary);
        runs.insert(run);
        return run;
    }

    private void writePlan(Scope scope, BillingRunDO run, Plan plan) {
        var parentIds = new HashMap<Long, Long>();
        for (var entry : plan.parents().entrySet()) {
            var parent = entry.getValue(); var w = parent.source();
            var claim = new BillingClaimDO();
            claim.setTenantId(scope.tenant()); claim.setProjectId(scope.project()); claim.setRunId(run.getId());
            claim.setWeighingId(w.weighingId()); claim.setReviewId(w.reviewId()); claim.setReviewRevision(w.reviewRevision());
            claim.setAllocationMode("DOUBLE_BIN_AGGREGATE".equals(w.mode()) ? 1 : 0);
            claim.setOccurredAt(w.occurredAt()); claim.setWasteType(w.wasteType()); claim.setReviewedWeight(w.reviewedWeight());
            claim.setSourceSnapshot(parent.snapshot()); claim.setSourceSha256(hash(parent.snapshot()));
            claim.setStatus(DRAFT); claim.setActiveMarker(1);
            claims.insert(claim);
            parentIds.put(entry.getKey(), claim.getId());
        }
        var groups = plan.charges().stream().collect(Collectors.groupingBy(c -> c.items().get(0).producer(), TreeMap::new, Collectors.toList()));
        for (var entry : groups.entrySet()) {
            var bill = new BillingBillDO();
            bill.setTenantId(scope.tenant()); bill.setProjectId(scope.project()); bill.setRunId(run.getId());
            bill.setProducerId(entry.getKey()); bill.setProducerNameSnapshot(entry.getValue().get(0).items().get(0).name());
            bill.setAmount(bounded(entry.getValue().stream().map(Charge::amount).reduce(BigDecimal.ZERO, BigDecimal::add), 18, 2));
            bills.insert(bill);
            for (var charge : entry.getValue()) {
                var rule = charge.items().get(0).rule();
                var line = new BillingLineDO();
                line.setTenantId(scope.tenant()); line.setProjectId(scope.project()); line.setBillId(bill.getId());
                line.setRuleId(rule.getId()); line.setWasteType(rule.getWasteType()); line.setLineType(rule.getPricingMode());
                line.setWeightKg(charge.weight()); line.setUnitPrice(rule.getUnitPrice()); line.setAmount(charge.amount());
                line.setRuleSnapshot(charge.ruleSnapshot()); lines.insert(line);
                for (var item : charge.items()) {
                    var basis = new BillingBasisDO();
                    basis.setTenantId(scope.tenant()); basis.setProjectId(scope.project()); basis.setLineId(line.getId());
                    basis.setProducerId(item.producer()); basis.setClaimId(parentIds.get(item.parent()));
                    basis.setWeighingDetailId(item.detail() == 0 ? null : item.detail());
                    basis.setWeightKg(item.weight()); basis.setSourceKey(item.key()); basis.setSourceSnapshot(item.snapshot());
                    basis.setStatus(DRAFT); basis.setActiveMarker(1); bases.insert(basis);
                }
            }
        }
    }

    static Result result(BillingRunDO run) {
        return new Result(run.getId().toString(), run.getVersion(), run.getBasisSha256());
    }

    public static YearMonth month(String value) {
        require(value != null && value.matches("[1-9][0-9]{3}-(0[1-9]|1[0-2])"));
        return YearMonth.parse(value);
    }
}
