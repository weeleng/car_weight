package cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing.vo;

public record WeighingOriginalRespVO(long weighingId, long sourceEventId, String originalBase64, String sha256) {}
