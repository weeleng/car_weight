package cn.iocoder.yudao.module.sanitation.device.api.ingress;

import cn.iocoder.yudao.module.sanitation.device.api.ingress.dto.SourceGrantDTO;
import cn.iocoder.yudao.module.sanitation.device.api.ingress.dto.TerminalIdentityDTO;
import cn.iocoder.yudao.module.sanitation.device.service.terminal.TerminalIngressService;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public final class TerminalIngressApiImpl implements TerminalIngressApi {
    private final TerminalIngressService service;

    public TerminalIngressApiImpl(TerminalIngressService service) {
        this.service = service;
    }

    @Override
    public Optional<TerminalIdentityDTO> authenticate(byte[] token) {
        return service.authenticate(token);
    }

    @Override
    public Optional<SourceGrantDTO> findSource(long terminal, long tenant, String issuer, String deviceUid) {
        return service.findSource(terminal, tenant, issuer, deviceUid);
    }

    @Override
    public boolean hasResource(long terminalId, long tenantId, long projectId, long vehicleId) {
        return service.hasResource(terminalId, tenantId, projectId, vehicleId);
    }

    @Override
    public boolean lockCurrentAuthorization(TerminalIdentityDTO terminal, SourceGrantDTO grant,
                                            String issuer, String deviceUid) {
        return service.lockCurrentAuthorization(terminal, grant, issuer, deviceUid);
    }
}
