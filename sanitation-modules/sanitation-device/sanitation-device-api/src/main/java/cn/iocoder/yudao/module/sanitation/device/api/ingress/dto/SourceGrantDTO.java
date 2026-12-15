package cn.iocoder.yudao.module.sanitation.device.api.ingress.dto;

/** Trusted projection of one active database source grant. */
public record SourceGrantDTO(long grantId, long terminalId, long tenantId, long projectId, long vehicleId,
                             long grantVersion) { }
