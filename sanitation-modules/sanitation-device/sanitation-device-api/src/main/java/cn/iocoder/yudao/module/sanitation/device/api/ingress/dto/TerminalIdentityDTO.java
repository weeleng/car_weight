package cn.iocoder.yudao.module.sanitation.device.api.ingress.dto;

import java.time.Instant;

/** Non-secret identity derived from a verified terminal credential. */
public record TerminalIdentityDTO(long terminalId, String terminalUid, long tenantId, long credentialVersion, Instant expiresAt) { }
