package cn.iocoder.yudao.module.sanitation.operation.service.delivery;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.weighing.WeighingRecordDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.weighing.WeighingRecordMapper;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery.vo.DeliveryVO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.delivery.DeliveryRecordDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.delivery.DeliveryRecordMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.delivery.DeliveryRevisionDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.delivery.DeliveryRevisionMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.delivery.TransportBatchDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.delivery.TransportBatchMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.delivery.TransportBatchWeighingDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.delivery.TransportBatchWeighingMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.delivery.DeliveryLedgerMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.delivery.DeliveryLogDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.delivery.DeliveryLogMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;

import static cn.iocoder.yudao.module.sanitation.operation.service.delivery.DeliveryRules.*;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@RequiredArgsConstructor
@Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
public class DeliveryLedgerService {
    private final ProjectAccessApi access;
    private final TransportBatchMapper batches;
    private final TransportBatchWeighingMapper links;
    private final DeliveryRecordMapper deliveries;
    private final DeliveryRevisionMapper revisions;
    private final DeliveryLedgerMapper ledger;
    private final DeliveryLogMapper logs;
    private final WeighingRecordMapper records;
    private final TransportBatchService transport;
    private final DeliveryCommandSupport commands;

    record Basis(String digest,String json,int records,int effective,int pending,int excluded,BigDecimal kg) {}
    public record Line(String id, String occurredAt, String reviewStatus, String measurementStatus, String timeQuality) {}
    public record Preview(String digest,int records,int effective,int pending,int excluded,String effectiveKg,
                          String differenceKg,String differenceRate,boolean basisChanged,boolean exceedsReminder) {}
    public record Detail(TransportBatchDO batch,DeliveryRecordDO delivery,DeliveryRevisionDO latest,
                         DeliveryRevisionDO accepted,DeliveryRevisionDO reconciled,Preview preview,String currentBasis,
                         PageResult<TransportBatchWeighingDO> links) {}
    public record LedgerRow(String batchId,String projectId,String vehicleId,String plate,String facility,
                            String wasteType,LocalDate workDate,int batchStatus,String deliveryId,Integer deliveryStatus,
                            Integer deliveryVersion,String businessTime,String receivedKg,String snapshotKg,
                            String currentKg,Preview preview,Integer reconciliationStatus) {}

    Basis capture(TransportBatchDO batch) {
        long tenant=access.requireTenant();
        var rows=ledger.basis(tenant,batch.getProjectId(),batch.getId());
        check(rows.size()<=1000);
        var entries=new ArrayList<Object>();
        BigDecimal total=null;
        int effective=0;
        int excluded=0;
        for (var row : rows) {
            var decision=row.decision();
            boolean measured=("CONFIRMED".equals(decision)||"CORRECTED".equals(decision))
                    && row.weight()!=null && row.weight().signum()>=0;
            if (measured) {
                effective++;
                total=total==null?row.weight():total.add(row.weight());
            } else if ("EXCLUDED".equals(decision)) excluded++;
            entries.add(Arrays.asList(s(row.weighingId()),s(row.linkId()),time(row.occurredAt()),s(row.reviewId()),
                    row.revision()==null?null:row.revision().toString(),decision,measured?amount(row.weight()):null));
        }
        var json=commands.bounded(entries);
        return new Basis(DeliveryCommandSupport.hash(json.getBytes(StandardCharsets.UTF_8)),json,rows.size(),
                effective,rows.size()-effective-excluded,excluded,total);
    }

    public PageResult<TransportBatchDO> batches(DeliveryVO.Page req) {
        var scope=scope(req);
        if (scope.isEmpty()) return new PageResult<>(0L);
        var result=batches.selectPage(new Page<>(req.getPageNo(),req.getPageSize()),
                Wrappers.<TransportBatchDO>lambdaQuery().in(TransportBatchDO::getProjectId,scope)
                    .between(TransportBatchDO::getWorkDate,req.getDateFrom(),req.getDateTo())
                    .eq(req.getStatus()!=null,TransportBatchDO::getStatus,req.getStatus())
                    .eq(req.getVehicleId()!=null,TransportBatchDO::getVehicleId,req.getVehicleId())
                    .eq(req.getFacilityId()!=null,TransportBatchDO::getFacilityId,req.getFacilityId())
                    .eq(req.getWasteType()!=null,TransportBatchDO::getWasteType,req.getWasteType())
                    .orderByDesc(TransportBatchDO::getWorkDate,TransportBatchDO::getId));
        return new PageResult<>(result.getRecords(),result.getTotal());
    }

    public TransportBatchDO batch(long id) {
        access.requireTenant();
        var row=batches.selectById(id);
        if (row==null) throw exception(FORBIDDEN);
        access.requireProject(row.getProjectId());
        return row;
    }

    public DeliveryRecordDO record(long id) {
        access.requireTenant();
        var row=deliveries.selectById(id);
        if (row==null) throw exception(FORBIDDEN);
        access.requireProject(row.getProjectId());
        return row;
    }

    DeliveryRevisionDO latest(long id) {
        return last(id,null);
    }

    private DeliveryRevisionDO last(long id,Integer action) {
        return revisions.selectOne(Wrappers.<DeliveryRevisionDO>lambdaQuery()
                .eq(DeliveryRevisionDO::getDeliveryId,id).eq(action!=null,DeliveryRevisionDO::getActionType,action)
                .orderByDesc(DeliveryRevisionDO::getRevision).last("LIMIT 1"));
    }

    public Detail detail(long batchId,int page,int size) {
        var batch=batch(batchId);
        var delivery=deliveries.selectOne(Wrappers.<DeliveryRecordDO>lambdaQuery()
                .eq(DeliveryRecordDO::getBatchId,batchId));
        var latest=delivery==null?null:latest(delivery.getId());
        var accepted=delivery==null?null:last(delivery.getId(),2);
        var reconciled=delivery==null?null:last(delivery.getId(),4);
        var basis=capture(batch);
        boolean valid=delivery!=null && delivery.getStatus()==ACCEPTED;
        return new Detail(batch,delivery,latest,accepted,reconciled,
                preview(basis,valid?latest.getReceivedNetWeight():null,valid?latest.getBasisSha256():null,
                        valid?latest.getReminderPct():null),basis.json(),links(batchId,page,size));
    }

    private static Preview preview(Basis b,BigDecimal received,String original,BigDecimal threshold) {
        var delta=difference(received,b.kg(),b.pending());
        return new Preview(b.digest(),b.records(),b.effective(),b.pending(),b.excluded(),amount(b.kg()),
                amount(delta),amount(rate(delta,b.kg())),original!=null&&!original.equals(b.digest()),
                exceeds(delta,b.kg(),threshold));
    }

    public PageResult<DeliveryRevisionDO> revisions(long id,int page,int size) {
        record(id);
        var result=revisions.selectPage(new Page<>(page,size),Wrappers.<DeliveryRevisionDO>lambdaQuery()
                .eq(DeliveryRevisionDO::getDeliveryId,id).orderByDesc(DeliveryRevisionDO::getRevision));
        return new PageResult<>(result.getRecords(),result.getTotal());
    }

    public PageResult<TransportBatchWeighingDO> links(long id,int page,int size) {
        batch(id);
        var result=links.selectPage(new Page<>(page,size),Wrappers.<TransportBatchWeighingDO>lambdaQuery()
                .eq(TransportBatchWeighingDO::getBatchId,id).eq(TransportBatchWeighingDO::getStatus,1)
                .orderByAsc(TransportBatchWeighingDO::getId));
        return new PageResult<>(result.getRecords(),result.getTotal());
    }

    public PageResult<DeliveryLogDO> logs(long id,int page,int size) {
        var batch=batch(id);
        var result=logs.selectPage(new Page<>(page,size),Wrappers.<DeliveryLogDO>lambdaQuery()
                .eq(DeliveryLogDO::getProjectId,batch.getProjectId()).eq(DeliveryLogDO::getTargetType,0)
                .eq(DeliveryLogDO::getTargetId,id).orderByDesc(DeliveryLogDO::getId));
        return new PageResult<>(result.getRecords(),result.getTotal());
    }

    public PageResult<Line> candidates(long id,DeliveryVO.Page req) {
        var batch=batch(id);
        long tenant=access.requireTenant();
        dates(req.getDateFrom(),req.getDateTo());
        if (req.getProjectId()!=null && !req.getProjectId().equals(batch.getProjectId())) throw exception(FORBIDDEN);
        if (batch.getStatus()==CANCELLED) return new PageResult<>(0L);
        var start=dayStart(req.getDateFrom());
        var end=dayStart(req.getDateTo().plusDays(1));
        if (start.isBefore(batch.getWindowStart())) start=batch.getWindowStart();
        if (end.isAfter(batch.getWindowEnd())) end=batch.getWindowEnd();
        if (!start.isBefore(end)) return new PageResult<>(0L);
        var page = new ArrayList<WeighingRecordDO>();
        long count=0;
        long skip=(long)(req.getPageNo()-1)*req.getPageSize();
        WeighingRecordDO cursor=null;
        for (;;) {
            var after=cursor;
            var raw=records.selectList(Wrappers.<WeighingRecordDO>lambdaQuery()
                    .eq(WeighingRecordDO::getProjectId,batch.getProjectId()).eq(WeighingRecordDO::getVehicleId,batch.getVehicleId())
                    .eq(WeighingRecordDO::getWasteType,batch.getWasteType())
                    .eq(WeighingRecordDO::getTimeQuality,"VERIFIED_DEVICE_TIME")
                    .ge(WeighingRecordDO::getOccurredAt,start).lt(WeighingRecordDO::getOccurredAt,end)
                    .and(after!=null, q -> q.gt(WeighingRecordDO::getOccurredAt,after.getOccurredAt())
                            .or(tie -> tie.eq(WeighingRecordDO::getOccurredAt,after.getOccurredAt())
                                    .gt(WeighingRecordDO::getId,after.getId())))
                    .orderByAsc(WeighingRecordDO::getOccurredAt,WeighingRecordDO::getId).last("LIMIT 100"));
            if (raw.isEmpty()) break;
            cursor=raw.get(raw.size()-1);
            var active=new HashSet<Long>();
            for (var link : links.selectList(Wrappers.<TransportBatchWeighingDO>lambdaQuery()
                    .eq(TransportBatchWeighingDO::getStatus,1)
                    .in(TransportBatchWeighingDO::getWeighingId,raw.stream().map(WeighingRecordDO::getId).toList()))) {
                active.add(link.getWeighingId());
            }
            for (var record : raw) if (!active.contains(record.getId()) && transport.eligible(tenant,batch,record)) {
                if (count++>=skip && page.size()<req.getPageSize()) page.add(record);
            }
            if (raw.size()<100) break;
        }
        if (page.isEmpty()) return new PageResult<>(List.of(), count);
        var statuses = new HashMap<Long, String>();
        for (var review : ledger.candidateReviews(tenant, batch.getProjectId(),
                page.stream().map(WeighingRecordDO::getId).toList())) {
            statuses.put(review.weighingId(), review.reviewStatus());
        }
        var result = page.stream().map(record -> new Line(s(record.getId()), time(record.getOccurredAt()),
                statuses.get(record.getId()), record.getMeasurementStatus(), record.getTimeQuality())).toList();
        return new PageResult<>(result, count);
    }

    public PageResult<LedgerRow> ledger(DeliveryVO.Page req, boolean export) {
        var scope=scope(req);
        if (scope.isEmpty()) return new PageResult<>(0L);
        long tenant=access.requireTenant();
        var start=dayStart(req.getDateFrom());
        var end=dayStart(req.getDateTo().plusDays(1));
        long total=ledger.count(tenant,scope,req,start,end);
        if (export) check(total<=10_000);
        int limit=export?10_000:req.getPageSize();
        long offset=export?0:(long)(req.getPageNo()-1)*limit;
        var rows=new ArrayList<LedgerRow>();
        for (var row : ledger.rows(tenant,scope,req,start,end,limit,offset)) {
            var basis=capture(batch(row.batchId()));
            var preview=preview(basis,row.receivedKg(),row.deliveryStatus()!=null&&row.deliveryStatus()==ACCEPTED
                    ?row.snapshotDigest():null,null);
            rows.add(new LedgerRow(s(row.batchId()),s(row.projectId()),s(row.vehicleId()),row.plate(),row.facility(),
                    row.wasteType(),row.workDate(),row.batchStatus(),s(row.deliveryId()),row.deliveryStatus(),
                    row.deliveryVersion(),time(row.businessTime()),amount(row.receivedKg()),amount(row.snapshotKg()),
                    amount(basis.kg()),preview,row.reconciliationStatus()));
        }
        return new PageResult<>(rows,total);
    }

    private Set<Long> scope(DeliveryVO.Page req) {
        dates(req.getDateFrom(),req.getDateTo());
        if (req.getProjectId()==null) return access.currentScope().orElseThrow().projects();
        access.requireProject(req.getProjectId());
        return Set.of(req.getProjectId());
    }

    static String amount(BigDecimal n) { return n==null?null:n.toPlainString(); }
    private static String s(Long id) { return id==null?null:id.toString(); }
    static String time(LocalDateTime at) { return at==null?null:java.time.format.DateTimeFormatter.ISO_INSTANT
            .format(at.toInstant(ZoneOffset.UTC)); }
}
