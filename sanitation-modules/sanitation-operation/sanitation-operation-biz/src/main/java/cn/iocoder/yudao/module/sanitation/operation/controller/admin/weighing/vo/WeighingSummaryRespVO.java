package cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing.vo;

import java.math.BigDecimal;

public record WeighingSummaryRespVO(long recordCount, BigDecimal reportedNetWeight, long confirmedCount) {}
