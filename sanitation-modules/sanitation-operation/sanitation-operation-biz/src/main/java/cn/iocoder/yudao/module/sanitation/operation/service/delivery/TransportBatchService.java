package cn.iocoder.yudao.module.sanitation.operation.service.delivery;

import cn.iocoder.yudao.module.sanitation.base.api.DisposalFacilityApi;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.device.api.DeliveryVehicleApi;
import cn.iocoder.yudao.module.sanitation.device.api.CollectionVehicleApi;
import cn.iocoder.yudao.module.sanitation.device.api.VehicleAttributionApi;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.weighing.WeighingRecordDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.weighing.WeighingRecordMapper;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery.vo.DeliveryVO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.delivery.TransportBatchDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.delivery.TransportBatchWeighingDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.delivery.TransportBatchMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.delivery.TransportBatchWeighingMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.delivery.DeliveryRecordDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.delivery.DeliveryRecordMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.time.*;
import java.util.*;

import static cn.iocoder.yudao.module.sanitation.operation.service.delivery.DeliveryRules.*;
import static cn.iocoder.yudao.module.sanitation.operation.service.delivery.DeliveryCommandSupport.*;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@RequiredArgsConstructor
public class TransportBatchService {
    private final ProjectAccessApi access;
    private final DisposalFacilityApi facilities;
    private final DeliveryVehicleApi history;
    private final CollectionVehicleApi vehicles;
    private final VehicleAttributionApi attribution;
    private final TransportBatchMapper batches;
    private final TransportBatchWeighingMapper links;
    private final WeighingRecordMapper records;
    private final DeliveryRecordMapper deliveries;
    private final DeliveryCommandSupport commands;

    @Transactional(isolation=Isolation.READ_COMMITTED,rollbackFor=Exception.class)
    public Result save(DeliveryVO.BatchSave input, boolean create) {
        var req=input.command();
        check(create==(req.id()==null) && create==(req.expectedVersion()==null));
        return commands.execute(req,0,create?"BATCH_CREATE":"BATCH_UPDATE",true,input,()->{
            var start=utc(input.windowStart());
            var end=utc(input.windowEnd());
            var departed=utc(input.departedAt());
            var old=create?null:read(req.projectId(),req.id());
            check(old==null || old.getVehicleId().equals(input.vehicleId()));
            var v=history.lockWindow(req.projectId(),input.vehicleId(),start,departed);
            var now=batches.databaseTime();
            window(start,end,departed,now);
            if (!day(departed).equals(day(now)) || v.historicalEntry() || !create) reason(req.reason());
            var batch=create?new TransportBatchDO():lock(req);
            Object before=create?null:state(batch);
            if (!create) {
                check(batch.getStatus()==DRAFT);
                if (active(batch.getId())>0) {
                    check(start.equals(batch.getWindowStart()) && end.equals(batch.getWindowEnd())
                            && departed.equals(batch.getDepartedAt()));
                }
            }
            check(batches.selectCount(Wrappers.<TransportBatchDO>lambdaQuery()
                    .eq(TransportBatchDO::getVehicleId,input.vehicleId()).ne(TransportBatchDO::getStatus,CANCELLED)
                    .ne(!create,TransportBatchDO::getId,req.id())
                    .lt(TransportBatchDO::getWindowStart,end).gt(TransportBatchDO::getWindowEnd,start))==0);
            batch.setProjectId(req.projectId()); batch.setVehicleId(input.vehicleId());
            batch.setStartVehicleHistoryId(v.historyId()); batch.setPlateSnapshot(v.plate()); batch.setWasteType(v.wasteType());
            batch.setWindowStart(start); batch.setWindowEnd(end); batch.setDepartedAt(departed);
            batch.setWorkDate(day(start)); batch.setRemark(input.remark()); batch.setStatus(DRAFT);
            snapshot(batch,input.facilityId(),now);
            if (create) {
                batch.setVersion(1);
                batches.insert(batch);
            } else bump(batch);
            return new Change(Result.batch(batch.getId(),batch.getVersion()),before,state(batch));
        });
    }

    @Transactional(isolation=Isolation.READ_COMMITTED,rollbackFor=Exception.class)
    public Result transition(DeliveryVO.Command req, boolean dispatch) {
        long id=target(req.id(),req.expectedVersion());
        return commands.execute(req,0,dispatch?"BATCH_DISPATCH":"BATCH_CANCEL",true,req,()->{
            var old=read(req.projectId(),id);
            DeliveryVehicleApi.Snapshot v=null;
            if (dispatch) v=history.lockWindow(req.projectId(),old.getVehicleId(),old.getWindowStart(),old.getDepartedAt());
            else vehicles.lockAssignedTaskVehicle(req.projectId(),old.getVehicleId());
            var row=lock(req);
            var before=state(row);
            var now=batches.databaseTime();
            var released=new ArrayList<Object>();
            if (dispatch) {
                check(row.getStatus()==DRAFT && v!=null && v.wasteType().equals(row.getWasteType()));
                window(row.getWindowStart(),row.getWindowEnd(),row.getDepartedAt(),now);
                if (!day(row.getDepartedAt()).equals(day(now)) || v.historicalEntry() || active(id)==0) reason(req.reason());
                snapshot(row,row.getFacilityId(),now);
                row.setStartVehicleHistoryId(v.historyId()); row.setPlateSnapshot(v.plate());
                row.setDispatchedAt(now);
                row.setStatus(TRANSIT);
            } else {
                reason(req.reason());
                check(row.getStatus()==DRAFT || row.getStatus()==TRANSIT);
                var delivery=lockRecord(row);
                check(delivery==null || delivery.getStatus()!=ACCEPTED);
                for (var link : links.selectList(Wrappers.<TransportBatchWeighingDO>lambdaQuery()
                        .eq(TransportBatchWeighingDO::getBatchId,id).eq(TransportBatchWeighingDO::getStatus,1)
                        .orderByAsc(TransportBatchWeighingDO::getId).last("FOR UPDATE"))) {
                    var original=state(link);
                    release(link,now,req.reason());
                    released.add(List.of(original,state(link)));
                }
                row.setStatus(CANCELLED);
            }
            bump(row);
            return new Change(Result.batch(id,row.getVersion()),before,Map.of("batch",state(row),"released",released));
        });
    }

    @Transactional(isolation=Isolation.READ_COMMITTED,rollbackFor=Exception.class)
    public Result associate(DeliveryVO.Link input, boolean add, boolean adjust) {
        var req=input.command();
        long id=target(req.id(),req.expectedVersion());
        var sorted=new TreeSet<Long>(input.weighingIds());
        check(sorted.size()==input.weighingIds().size());
        return commands.execute(req,0,add?(adjust?"BATCH_LINK_ADJUST":"BATCH_LINK"):"BATCH_UNLINK",
                adjust||!add, sorted,()->{
            if (adjust||!add) reason(req.reason());
            var old=read(req.projectId(),id);
            vehicles.lockAssignedTaskVehicle(req.projectId(),old.getVehicleId());
            var row=lock(req);
            check(row.getStatus()!=CANCELLED && (row.getStatus()!=DELIVERED || adjust || !add));
            lockRecord(row);
            if (add) check(active(id)+sorted.size()<=1000);
            long tenant=access.requireTenant();
            var byWeighing=new HashMap<Long,TransportBatchWeighingDO>();
            for (var link : links.selectList(Wrappers.<TransportBatchWeighingDO>lambdaQuery()
                    .eq(TransportBatchWeighingDO::getProjectId,req.projectId())
                    .in(TransportBatchWeighingDO::getWeighingId,sorted).orderByAsc(TransportBatchWeighingDO::getId)
                    .last("FOR UPDATE"))) byWeighing.put(link.getWeighingId(),link);
            var now=batches.databaseTime();
            var before=state(row);
            var changes=new ArrayList<Object>();
            for (long weighing : sorted) {
                var link=byWeighing.get(weighing);
                var previous=link==null?null:state(link);
                if (add) {
                    var record=records.selectOne(Wrappers.<WeighingRecordDO>lambdaQuery()
                            .eq(WeighingRecordDO::getProjectId,row.getProjectId())
                            .eq(WeighingRecordDO::getVehicleId,row.getVehicleId())
                            .eq(WeighingRecordDO::getId,weighing));
                    check(eligible(tenant,row,record) && (link==null || link.getStatus()==0 && link.getBatchId()==null));
                    if (link==null) {
                        link=new TransportBatchWeighingDO();
                        link.setProjectId(row.getProjectId()); link.setWeighingId(weighing);
                    }
                    link.setBatchId(id); link.setStatus(1); link.setLinkedAt(now);
                    link.setReason(req.reason()==null?"":req.reason());
                    if (link.getId()==null) links.insert(link); else links.updateById(link);
                } else {
                    check(link!=null && link.getStatus()==1 && Objects.equals(link.getBatchId(),id));
                    release(link,now,req.reason());
                }
                changes.add(Arrays.asList(previous,state(link)));
            }
            bump(row);
            return new Change(Result.batch(id,row.getVersion()),before,Map.of("batch",state(row),"links",changes));
        });
    }

    boolean eligible(long tenant, TransportBatchDO batch, WeighingRecordDO record) {
        if (record==null || !"VERIFIED_DEVICE_TIME".equals(record.getTimeQuality())
                || record.getOccurredAt()==null || record.getVehicleHistoryId()==null
                || !Objects.equals(record.getWasteType(),batch.getWasteType())
                || record.getOccurredAt().isBefore(batch.getWindowStart()) || !record.getOccurredAt().isBefore(batch.getWindowEnd()))
            return false;
        var at=attribution.findAt(tenant,batch.getProjectId(),batch.getVehicleId(),
                record.getOccurredAt().toInstant(ZoneOffset.UTC));
        return at!=null && at.historyId()==record.getVehicleHistoryId() && at.wasteType().equals(batch.getWasteType());
    }

    TransportBatchDO read(long project,long id) {
        var batch=batches.selectById(id);
        if (batch==null || batch.getProjectId()!=project) throw exception(FORBIDDEN);
        return batch;
    }

    TransportBatchDO lock(DeliveryVO.Command req) {
        return lock(req.projectId(),req.id(),req.expectedVersion());
    }

    TransportBatchDO lock(long project,long id,int version) {
        var row=batches.lock(project,id);
        check(row!=null && row.getVersion()==version);
        return row;
    }

    DeliveryRecordDO lockRecord(TransportBatchDO batch) {
        return deliveries.selectOne(Wrappers.<DeliveryRecordDO>lambdaQuery()
                .eq(DeliveryRecordDO::getProjectId,batch.getProjectId()).eq(DeliveryRecordDO::getBatchId,batch.getId())
                .last("FOR UPDATE"));
    }

    void bump(TransportBatchDO row) {
        row.setVersion(Math.incrementExact(row.getVersion()));
        batches.updateById(row);
    }

    private long active(long id) {
        return links.selectCount(Wrappers.<TransportBatchWeighingDO>lambdaQuery()
                .eq(TransportBatchWeighingDO::getBatchId,id).eq(TransportBatchWeighingDO::getStatus,1));
    }

    private void release(TransportBatchWeighingDO link, LocalDateTime now, String reason) {
        link.setBatchId(null); link.setStatus(0); link.setLinkedAt(now); link.setReason(reason);
        links.updateById(link);
    }

    private void snapshot(TransportBatchDO row,long id,LocalDateTime now) {
        var facility=facilities.requireEnabled(row.getProjectId(),id);
        check((facility.wasteMask() & bit(row.getWasteType()))!=0);
        row.setFacilityId(id); row.setFacilityVersion(facility.version()); row.setFacilityNameSnapshot(facility.name());
        row.setFacilityOperatorSnapshot(facility.operator()); row.setFacilityAddressSnapshot(facility.address());
        row.setFacilityWasteMask(facility.wasteMask()); row.setFacilitySnapshotAt(now);
    }

    static Object state(TransportBatchDO b) {
        return Arrays.asList(b.getId(),b.getProjectId(),b.getVehicleId(),b.getStartVehicleHistoryId(),
                b.getPlateSnapshot(),b.getWasteType(),b.getFacilityId(),b.getFacilityVersion(),b.getFacilityNameSnapshot(),
                b.getFacilityOperatorSnapshot(),b.getFacilityAddressSnapshot(),b.getFacilityWasteMask(),b.getFacilitySnapshotAt(),
                b.getWorkDate(),b.getWindowStart(),b.getWindowEnd(),b.getDepartedAt(),b.getDispatchedAt(),
                b.getStatus(),b.getVersion(),b.getRemark());
    }

    private static Object state(TransportBatchWeighingDO link) {
        return Arrays.asList(link.getId(),link.getBatchId(),link.getWeighingId(),link.getStatus(),link.getLinkedAt(),link.getReason());
    }
}
