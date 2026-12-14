package cn.iocoder.yudao.module.sanitation.device.api.ingress.dto;

/** Non-secret identity derived from a verified terminal credential. */
public record TerminalIdentityDTO(long terminalId, String terminalUid, long tenantId, long credentialVersion) { }
