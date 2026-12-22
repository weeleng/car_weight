package cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection.vo;

import java.time.LocalDate;

public record CollectionPlanRespVO(String id, String number, String projectId, String name, LocalDate workDate,
                                   int type, int status, int version, String remark,
                                   long completed, long nonCancelled, long cancelled) {}
