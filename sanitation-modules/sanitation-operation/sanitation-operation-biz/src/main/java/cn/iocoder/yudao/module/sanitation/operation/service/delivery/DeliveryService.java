package cn.iocoder.yudao.module.sanitation.operation.service.delivery;

import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.sanitation.device.api.CollectionVehicleApi;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery.vo.DeliveryVO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.delivery.DeliveryRecordDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.delivery.DeliveryRevisionDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.delivery.DeliveryRecordMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.delivery.DeliveryRevisionMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.delivery.TransportBatchDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.delivery.TransportBatchMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.delivery.DeliveryAttachmentDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.delivery.DeliveryAttachmentMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;

import static cn.iocoder.yudao.module.sanitation.operation.service.delivery.DeliveryRules.*;
import static cn.iocoder.yudao.module.sanitation.operation.service.delivery.DeliveryCommandSupport.*;

@Service
@RequiredArgsConstructor
public class DeliveryService {
    public enum Action { DRAFT, REJECT, ACCEPT, CORRECT, RECONCILE, VOID }

    private final DeliveryRecordMapper deliveries;
    private final DeliveryRevisionMapper revisions;
    private final DeliveryAttachmentMapper attachments;
    private final TransportBatchMapper batches;
    private final TransportBatchService transport;
    private final CollectionVehicleApi vehicles;
    private final DeliveryLedgerService ledger;
    private final DeliveryCommandSupport commands;

    @Transactional(isolation=Isolation.READ_COMMITTED,rollbackFor=Exception.class)
    public Result write(DeliveryVO.RecordCommand input, Action action, boolean create) {
        var req=input.command();
        check(create==(req.id()==null) && create==(req.expectedVersion()==null));
        reason(req.reason());
        boolean administrator=create || action==Action.DRAFT || action==Action.CORRECT || action==Action.VOID;
        return commands.execute(req,1,create?"DELIVERY_CREATE":"DELIVERY_"+action,administrator,input,()->{
            var old=transport.read(req.projectId(),input.batchId());
            vehicles.lockAssignedTaskVehicle(req.projectId(),old.getVehicleId());
            var batch=transport.lock(req.projectId(),input.batchId(),input.batchVersion());
            check(batch.getStatus()==TRANSIT || batch.getStatus()==DELIVERED);
            var delivery=transport.lockRecord(batch);
            boolean accepted=action==Action.CORRECT || action==Action.RECONCILE || action==Action.VOID;
            check(batch.getStatus()==(accepted?DELIVERED:TRANSIT));
            Object before=null;
            DeliveryRevisionDO prior=null;
            if (create) {
                check(delivery==null && action==Action.DRAFT && input.facts()==null);
                delivery=new DeliveryRecordDO();
                delivery.setProjectId(req.projectId()); delivery.setBatchId(batch.getId());
                delivery.setVersion(1); delivery.setStatus(DRAFT);
                deliveries.insert(delivery);
            } else {
                check(delivery!=null && delivery.getId().equals(req.id()) && delivery.getVersion().equals(req.expectedVersion())
                        && (delivery.getStatus()==ACCEPTED)==accepted);
                prior=ledger.latest(delivery.getId());
                check(prior!=null);
                before=state(delivery,prior,batch);
            }
            var revision=new DeliveryRevisionDO();
            var now=batches.databaseTime();
            var basis=ledger.capture(batch);
            int status=switch (action) {
                case DRAFT -> DRAFT;
                case REJECT -> REJECTED;
                case ACCEPT,CORRECT,RECONCILE -> ACCEPTED;
                case VOID -> VOIDED;
            };
            if (create) {
                revision.setWeightMode(0); revision.setSourceType(2); revision.setAttachmentData("[]");
            } else if (action==Action.RECONCILE || action==Action.VOID) {
                check(input.facts()==null);
                if (action==Action.RECONCILE) check(basis.digest().equals(input.expectedBasisSha256()));
                copyFacts(prior,revision);
            } else {
                check(input.facts()!=null);
                recordFacts(revision,input.facts(),action,batch,now);
                revision.setAttachmentData(attachmentData(delivery,input.facts().attachmentIds()));
            }
            revision.setProjectId(req.projectId()); revision.setFacilityId(batch.getFacilityId());
            revision.setDeliveryId(delivery.getId());
            revision.setRevision(create?1:Math.incrementExact(prior.getRevision()));
            revision.setActionType(action.ordinal()); revision.setResultStatus(status);
            revision.setReason(req.reason()); revision.setActorUserId(SecurityFrameworkUtils.getLoginUserId());
            revision.setActedAt(now); revision.setBasisAt(now);
            revision.setBasisData(basis.json()); revision.setBasisSha256(basis.digest());
            revision.setRecordCount(basis.records()); revision.setEffectiveCount(basis.effective());
            revision.setPendingCount(basis.pending()); revision.setExcludedCount(basis.excluded());
            revision.setEffectiveKg(basis.kg());
            var delta=status==ACCEPTED?difference(revision.getReceivedNetWeight(),basis.kg(),basis.pending()):null;
            revision.setDifferenceKg(delta); revision.setDifferenceRate(rate(delta,basis.kg()));
            revision.setReminderPct(action==Action.RECONCILE?threshold(input.reminderPct()):null);
            revision.setReconciliationStatus(delta==null?0:action==Action.RECONCILE?2:1);
            if (action==Action.ACCEPT || action==Action.CORRECT) claim(revision,delivery);
            revisions.insert(revision);
            if (!create) {
                delivery.setStatus(status); delivery.setVersion(Math.incrementExact(delivery.getVersion()));
                deliveries.updateById(delivery);
            }
            if (action==Action.ACCEPT) batch.setStatus(DELIVERED);
            if (action==Action.VOID) batch.setStatus(TRANSIT);
            transport.bump(batch);
            var result=new Result(delivery.getId().toString(),delivery.getVersion(),batch.getId().toString(),
                    batch.getVersion(),revision.getId().toString(),null);
            return new Change(result,before,state(delivery,revision,batch));
        });
    }

    private void recordFacts(DeliveryRevisionDO row,DeliveryVO.Facts f,Action action,TransportBatchDO batch,LocalDateTime now) {
        var at=utc(f.businessTime());
        check(at==null?action==Action.DRAFT:!at.isBefore(batch.getDepartedAt()) && !at.isAfter(now));
        var gross=weight(f.grossWeight());
        var tare=weight(f.tareWeight());
        var net=weight(f.netWeight());
        var grossAt=utc(f.grossAt());
        var tareAt=utc(f.tareAt());
        if (action==Action.REJECT) check(f.weightMode()==0);
        switch (f.weightMode()) {
            case 0 -> check(gross==null && tare==null && net==null && grossAt==null && tareAt==null);
            case 1 -> {
                check(gross!=null && tare!=null && gross.signum()>0 && gross.compareTo(tare)>=0);
                var exact=gross.subtract(tare);
                check(net==null || net.compareTo(exact)==0);
                net=exact;
                check((grossAt==null)==(tareAt==null));
                if (grossAt!=null) check(!grossAt.isBefore(batch.getDepartedAt()) && !tareAt.isBefore(grossAt)
                        && at!=null && !tareAt.isAfter(at));
            }
            case 2 -> check(gross==null && tare==null && grossAt==null && tareAt==null && net!=null);
            default -> throw new IllegalStateException("Unsupported weight mode");
        }
        var ticket=f.ticketNumber()==null?null:f.ticketNumber().strip();
        if (ticket!=null && ticket.isEmpty()) ticket=null;
        check((ticket==null)==(f.ticketDate()==null));
        if (ticket!=null) {
            check(ticket.codePointCount(0,ticket.length())<=128 && ticket.getBytes(StandardCharsets.UTF_8).length<=512
                    && ticket.codePoints().noneMatch(Character::isISOControl));
            check(at==null || !f.ticketDate().isAfter(day(at)));
        }
        row.setBusinessTime(at); row.setWeightMode(f.weightMode()); row.setSourceType(f.sourceType());
        row.setGrossWeight(gross); row.setTareWeight(tare); row.setReceivedNetWeight(net);
        row.setGrossAt(grossAt); row.setTareAt(tareAt);
        row.setTicketNumber(ticket); row.setTicketDate(f.ticketDate()); row.setReceiverName(f.receiverName());
    }

    private void claim(DeliveryRevisionDO row,DeliveryRecordDO delivery) {
        if (row.getTicketNumber()==null) return;
        byte[] claim=row.getTicketNumber().getBytes(StandardCharsets.UTF_8);
        var existing=revisions.selectOne(Wrappers.<DeliveryRevisionDO>lambdaQuery()
                .eq(DeliveryRevisionDO::getProjectId,row.getProjectId()).eq(DeliveryRevisionDO::getFacilityId,row.getFacilityId())
                .eq(DeliveryRevisionDO::getTicketDate,row.getTicketDate()).eq(DeliveryRevisionDO::getTicketClaim,claim));
        check(existing==null || existing.getDeliveryId().equals(delivery.getId()));
        if (existing==null) row.setTicketClaim(claim);
    }

    private String attachmentData(DeliveryRecordDO delivery,List<Long> ids) {
        if (ids.isEmpty()) return "[]";
        check(new TreeSet<>(ids).size()==ids.size());
        var rows=attachments.selectList(Wrappers.<DeliveryAttachmentDO>lambdaQuery()
                .eq(DeliveryAttachmentDO::getProjectId,delivery.getProjectId())
                .eq(DeliveryAttachmentDO::getDeliveryId,delivery.getId()).in(DeliveryAttachmentDO::getId,ids)
                .orderByAsc(DeliveryAttachmentDO::getId).last("FOR UPDATE"));
        check(rows.size()==ids.size());
        return commands.bounded(rows.stream().map(a->Map.of("id",a.getId().toString(),"name",a.getFileName(),
                "mediaType",a.getMediaType(),"sha256",a.getSha256(),"size",a.getByteLength())).toList());
    }

    private static void copyFacts(DeliveryRevisionDO source,DeliveryRevisionDO target) {
        target.setBusinessTime(source.getBusinessTime()); target.setWeightMode(source.getWeightMode());
        target.setGrossWeight(source.getGrossWeight()); target.setTareWeight(source.getTareWeight());
        target.setReceivedNetWeight(source.getReceivedNetWeight()); target.setGrossAt(source.getGrossAt());
        target.setTareAt(source.getTareAt()); target.setTicketNumber(source.getTicketNumber());
        target.setTicketDate(source.getTicketDate()); target.setReceiverName(source.getReceiverName());
        target.setSourceType(source.getSourceType()); target.setAttachmentData(source.getAttachmentData());
    }

    private static Object state(DeliveryRecordDO delivery,DeliveryRevisionDO revision,TransportBatchDO batch) {
        return List.of(delivery.getId(),delivery.getVersion(),delivery.getStatus(),revision.getId(),
                revision.getRevision(),batch.getId(),batch.getVersion(),batch.getStatus(),revision.getBasisSha256());
    }
}
