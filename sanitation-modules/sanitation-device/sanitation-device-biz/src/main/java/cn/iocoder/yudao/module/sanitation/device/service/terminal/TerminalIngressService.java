package cn.iocoder.yudao.module.sanitation.device.service.terminal;

import cn.iocoder.yudao.module.sanitation.device.api.ingress.dto.SourceGrantDTO;
import cn.iocoder.yudao.module.sanitation.device.api.ingress.dto.TerminalIdentityDTO;
import java.util.Optional;

public interface TerminalIngressService {
    Optional<TerminalIdentityDTO> authenticate(byte[] token);

    Optional<SourceGrantDTO> findSource(long terminalId, long tenantId, String issuer, String deviceUid);

    boolean hasResource(long terminalId, long tenantId, long projectId, long vehicleId);

    boolean lockCurrentAuthorization(TerminalIdentityDTO terminal, SourceGrantDTO grant,
                                     String issuer, String deviceUid);
}
