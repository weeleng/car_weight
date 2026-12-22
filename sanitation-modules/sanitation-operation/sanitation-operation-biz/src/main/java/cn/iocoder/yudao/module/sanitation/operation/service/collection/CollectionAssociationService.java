package cn.iocoder.yudao.module.sanitation.operation.service.collection;

import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.device.api.CollectionVehicleApi;
import cn.iocoder.yudao.module.sanitation.device.api.VehicleAttributionApi;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection.vo.CollectionLinkReqVO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.*;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.weighing.WeighingRecordDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.*;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.weighing.WeighingRecordMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;

import static cn.iocoder.yudao.module.sanitation.operation.service.collection.CollectionCommandSupport.*;
import static cn.iocoder.yudao.module.sanitation.operation.service.collection.CollectionRules.*;

@Service
@RequiredArgsConstructor
public class CollectionAssociationService {
    private final ProjectAccessApi access;
    private final CollectionVehicleApi vehicles;
    private final VehicleAttributionApi history;
    private final CollectionTaskService taskService;
    private final CollectionTaskMapper tasks;
    private final CollectionTaskWeighingMapper links;
    private final WeighingRecordMapper records;
    private final CollectionCommandSupport commands;

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Result change(CollectionLinkReqVO req, String action) {
        long id = existing(req.id(), req.expectedVersion());
        check(Set.of("LINK", "CONFIRM", "UNLINK", "REASSIGN").contains(action));
        boolean adjust = !"LINK".equals(action);
        boolean move = "REASSIGN".equals(action);
        boolean unlink = "UNLINK".equals(action);
        return commands.command(req.projectId(), req.requestId(), 1, "WEIGHING_" + action,
                req.reason(), adjust, req, () -> {
            if (adjust) {
                reason(req.reason());
            }
            var ids = new TreeSet<Long>(req.weighingIds());
            check(ids.size() == req.weighingIds().size());
            var initial = taskService.read(req.projectId(), id);
            if (move) {
                check(req.sourceTaskId() != null && req.sourceVersion() != null && req.sourceTaskId() != id);
                var source = taskService.read(req.projectId(), req.sourceTaskId());
                check(source.getVehicleId().equals(initial.getVehicleId()));
            } else {
                check(req.sourceTaskId() == null && req.sourceVersion() == null);
            }
            long tenant = access.requireTenant();
            vehicles.lockAssignedTaskVehicle(req.projectId(), initial.getVehicleId());
            CollectionTaskDO source = null;
            if (move && req.sourceTaskId() < id) {
                source = taskService.lock(req.projectId(), req.sourceTaskId(), req.sourceVersion());
            }
            var target = taskService.lock(req.projectId(), id, req.expectedVersion());
            if (move && source == null) {
                source = taskService.lock(req.projectId(), req.sourceTaskId(), req.sourceVersion());
            }
            var vehicleTasks = tasks.selectList(Wrappers.<CollectionTaskDO>lambdaQuery()
                    .eq(CollectionTaskDO::getProjectId, req.projectId())
                    .eq(CollectionTaskDO::getVehicleId, target.getVehicleId())
                    .isNotNull(CollectionTaskDO::getActualStart));
            var now = tasks.databaseTime();
            var before = new ArrayList<Object>();
            var after = new ArrayList<Object>();
            before.add(CollectionTaskService.state(target, List.of()));
            if (source != null) {
                before.add(CollectionTaskService.state(source, List.of()));
            }
            for (long weighingId : ids) {
                var record = records.selectOne(Wrappers.<WeighingRecordDO>lambdaQuery()
                        .eq(WeighingRecordDO::getTenantId, tenant).eq(WeighingRecordDO::getProjectId, req.projectId())
                        .eq(WeighingRecordDO::getVehicleId, target.getVehicleId()).eq(WeighingRecordDO::getId, weighingId));
                check(record != null);
                if (!unlink) {
                    check(eligible(tenant, target, record, now));
                    if (!adjust) {
                        check(vehicleTasks.stream().filter(task -> windowMatch(task, record, now)).count() == 1);
                    }
                }
                var link = links.selectOne(Wrappers.<CollectionTaskWeighingDO>lambdaQuery()
                        .eq(CollectionTaskWeighingDO::getProjectId, req.projectId())
                        .eq(CollectionTaskWeighingDO::getWeighingId, weighingId).last("FOR UPDATE"));
                if (move || unlink) {
                    long expected = unlink ? id : req.sourceTaskId();
                    check(link != null && link.getStatus() == 1 && Objects.equals(link.getTaskId(), expected));
                } else {
                    check(link == null || link.getStatus() == 0 && link.getTaskId() == null);
                }
                if (link == null) {
                    link = new CollectionTaskWeighingDO();
                    link.setProjectId(req.projectId());
                    link.setWeighingId(weighingId);
                } else {
                    before.add(state(link));
                }
                link.setMatchType(adjust ? 1 : 0);
                link.setStatus(unlink ? 0 : 1);
                link.setTaskId(unlink ? null : id);
                link.setLinkedAt(now);
                link.setReason(req.reason());
                if (link.getId() == null) {
                    links.insert(link);
                } else {
                    links.updateById(link);
                }
                after.add(state(link));
            }
            taskService.bump(target);
            after.add(CollectionTaskService.state(target, List.of()));
            if (source != null) {
                taskService.bump(source);
                after.add(CollectionTaskService.state(source, List.of()));
            }
            return new Change(new Result(Long.toString(id), target.getVersion(),
                    source == null ? null : Long.toString(source.getId()), source == null ? null : source.getVersion()),
                    before, after);
        });
    }

    boolean eligible(long tenant, CollectionTaskDO task, WeighingRecordDO record, LocalDateTime now) {
        if (!windowMatch(task, record, now)) {
            return false;
        }
        var at = history.findAt(tenant, task.getProjectId(), task.getVehicleId(),
                record.getOccurredAt().toInstant(ZoneOffset.UTC));
        return at != null && record.getVehicleHistoryId() == at.historyId()
                && Objects.equals(at.wasteType(), task.getStartWasteType());
    }

    static boolean windowMatch(CollectionTaskDO task, WeighingRecordDO record, LocalDateTime now) {
        return "VERIFIED_DEVICE_TIME".equals(record.getTimeQuality()) && record.getVehicleHistoryId() != null
                && Objects.equals(record.getWasteType(), task.getStartWasteType())
                && contains(task.getActualStart(), task.getActualEnd() == null ? now : task.getActualEnd(),
                record.getOccurredAt());
    }

    private static Object state(CollectionTaskWeighingDO row) {
        return Arrays.asList(row.getId(), row.getTaskId(), row.getWeighingId(), row.getStatus(),
                row.getMatchType(), row.getLinkedAt(), row.getReason());
    }
}
