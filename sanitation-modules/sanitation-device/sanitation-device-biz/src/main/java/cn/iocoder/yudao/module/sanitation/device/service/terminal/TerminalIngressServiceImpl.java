package cn.iocoder.yudao.module.sanitation.device.service.terminal;

import cn.iocoder.yudao.framework.tenant.core.util.TenantUtils;
import cn.iocoder.yudao.module.sanitation.device.api.ingress.dto.SourceGrantDTO;
import cn.iocoder.yudao.module.sanitation.device.api.ingress.dto.TerminalIdentityDTO;
import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.terminal.TerminalDO;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.terminal.SourceGrantMapper;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.terminal.TerminalMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public final class TerminalIngressServiceImpl implements TerminalIngressService {
    private static final Pattern SOURCE_ID = Pattern.compile("[A-Za-z0-9._:-]{1,64}");
    private final TerminalMapper terminals;
    private final SourceGrantMapper grants;

    public TerminalIngressServiceImpl(TerminalMapper terminals, SourceGrantMapper grants) {
        this.terminals = terminals;
        this.grants = grants;
    }

    @Override
    public Optional<TerminalIdentityDTO> authenticate(byte[] token) {
        if (token == null || token.length != 32) {
            return Optional.empty();
        }
        byte[] digest = sha256(token);
        try {
            return TenantUtils.executeIgnore(() -> identity(terminals.findByDigest(digest), now()));
        } finally {
            Arrays.fill(digest, (byte) 0);
        }
    }

    @Override
    public Optional<SourceGrantDTO> findSource(long terminal, long tenant, String issuer, String deviceUid) {
        if (!validSource(terminal, tenant, issuer, deviceUid)) {
            return Optional.empty();
        }
        return TenantUtils.execute(tenant, () -> source(terminal, tenant, issuer, deviceUid, now(), false));
    }

    @Override
    public boolean hasResource(long terminal, long tenant, long project, long vehicle) {
        return terminal > 0 && tenant > 0 && project > 0 && vehicle > 0
                && TenantUtils.execute(tenant, () -> grants.hasResource(terminal, project, vehicle, now()));
    }

    @Override
    public boolean lockCurrentAuthorization(TerminalIdentityDTO terminal, SourceGrantDTO grant,
                                            String issuer, String deviceUid) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()
                || terminal == null || grant == null
                || !validSource(terminal.terminalId(), terminal.tenantId(), issuer, deviceUid)) {
            return false;
        }
        return TenantUtils.execute(terminal.tenantId(), () -> {
            var current = identity(terminals.lockById(terminal.terminalId()), now());
            if (current.filter(terminal::equals).isEmpty()) {
                return false;
            }
            return source(terminal.terminalId(), terminal.tenantId(), issuer, deviceUid, now(), true)
                    .filter(grant::equals).isPresent();
        });
    }

    private Optional<SourceGrantDTO> source(long terminal, long tenant, String issuer, String deviceUid,
                                             LocalDateTime now, boolean lock) {
        var matches = grants.findActive(terminal, issuer.getBytes(StandardCharsets.US_ASCII),
                deviceUid.getBytes(StandardCharsets.US_ASCII), now, lock);
        if (matches.size() != 1) {
            return Optional.empty();
        }
        var row = matches.get(0);
        if (row.getTenantId() != tenant || row.getTerminalId() != terminal || row.getId() <= 0
                || row.getProjectId() <= 0 || row.getVehicleId() <= 0 || row.getGrantVersion() <= 0
                || !Boolean.TRUE.equals(row.getEnabled()) || !row.getExpiresAt().isAfter(now())) {
            return Optional.empty();
        }
        return Optional.of(new SourceGrantDTO(row.getId(), terminal, tenant, row.getProjectId(),
                row.getVehicleId(), row.getGrantVersion()));
    }

    private static Optional<TerminalIdentityDTO> identity(TerminalDO row, LocalDateTime now) {
        if (row == null || row.getId() <= 0 || !Boolean.TRUE.equals(row.getEnabled()) || row.getTenantId() <= 0
                || row.getCredentialVersion() <= 0 || !row.getExpiresAt().isAfter(now)) {
            return Optional.empty();
        }
        String terminalUid = new String(row.getTerminalUid(), StandardCharsets.US_ASCII);
        if (!SOURCE_ID.matcher(terminalUid).matches()) {
            return Optional.empty();
        }
        return Optional.of(new TerminalIdentityDTO(row.getId(), terminalUid, row.getTenantId(), row.getCredentialVersion(),
                row.getExpiresAt().toInstant(ZoneOffset.UTC)));
    }

    private static boolean validSource(long terminal, long tenant, String issuer, String device) {
        return terminal > 0 && tenant > 0 && issuer != null && device != null
                && SOURCE_ID.matcher(issuer).matches() && SOURCE_ID.matcher(device).matches();
    }

    private static LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    private static byte[] sha256(byte[] token) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(token);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
