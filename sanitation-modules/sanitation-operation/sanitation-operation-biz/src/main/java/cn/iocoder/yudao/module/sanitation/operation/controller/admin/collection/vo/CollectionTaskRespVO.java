package cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection.vo;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record CollectionTaskRespVO(String id, String number, String projectId, String planId, String vehicleId,
                                   String name, int type, int status, int version, LocalDate workDate,
                                   OffsetDateTime plannedStart, OffsetDateTime plannedEnd, OffsetDateTime actualStart,
                                   OffsetDateTime actualEnd, String plate, String wasteType, String remark) {}
