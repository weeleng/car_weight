package cn.iocoder.yudao.module.sanitation.event.service.ingress;

import cn.iocoder.yudao.module.sanitation.auth.core.AuthorizationRequest;
import cn.iocoder.yudao.module.sanitation.auth.core.TenantRef;
import cn.iocoder.yudao.module.sanitation.auth.core.TerminalId;
import cn.iocoder.yudao.module.sanitation.common.http.OriginalBytes;
import cn.iocoder.yudao.module.sanitation.common.http.SourceEventId;
import cn.iocoder.yudao.module.sanitation.event.config.TrackTestIngressProperties;
import cn.iocoder.yudao.module.sanitation.event.service.ingest.DatabaseAuthorizationVerifier;
import cn.iocoder.yudao.module.sanitation.event.service.ingest.IngestResult;
import cn.iocoder.yudao.module.sanitation.event.service.ingest.IngestService;
import cn.iocoder.yudao.module.sanitation.http.codec.OriginalPayload;
import cn.iocoder.yudao.module.sanitation.http.codec.TerminalJsonCodec;
import cn.iocoder.yudao.module.sanitation.ingress.core.IngressInput;

import java.util.Arrays;
import java.util.HexFormat;

public final class TrackTestIngressService {
    private final TrackTestIngressProperties properties;
    private final TrackTestEnvelopeParser parser;
    private final IngestService ingress;
    private final TerminalJsonCodec codec = new TerminalJsonCodec();

    public TrackTestIngressService(TrackTestIngressProperties properties, TrackTestEnvelopeParser parser, IngestService ingress) {
        this.properties = properties;
        this.parser = parser;
        this.ingress = ingress;
    }

    public IngestResult receive(String authorization, byte[] body) {
        if (!properties.enabled() || authorization == null || !authorization.matches("Bearer [0-9a-fA-F]{64}")) {
            return IngestResult.REJECTED;
        }
        byte[] token = HexFormat.of().parseHex(authorization, 7, authorization.length());
        try {
            var identity = parser.identify(body);
            var original = OriginalBytes.copyOf(body);
            var binding = properties.find(identity.alias()).orElse(null);
            if (binding == null) return IngestResult.REJECTED;
            // These request values describe the expected scope only. G12 authenticates the token,
            // resolves the actual source grant and rechecks both records inside the insert transaction.
            var scope = new AuthorizationRequest(new TerminalId(binding.terminalUid()),
                    new TenantRef(Long.toString(binding.tenantId())),
                    DatabaseAuthorizationVerifier.resource(binding.projectId(), binding.vehicleId()),
                    DatabaseAuthorizationVerifier.INGEST);
            var source = new SourceEventId(binding.issuer(), binding.deviceUid(), identity.epoch(), identity.eventSeq());
            try (var request = new IngressInput(token, scope, codec.write(TrackTestIngressProperties.VERSIONS),
                    codec.write(source), codec.write(new OriginalPayload(original, original.sha256())))) {
                return ingress.persist(request);
            }
        } catch (IllegalArgumentException | NullPointerException invalid) {
            return IngestResult.REJECTED;
        } finally {
            Arrays.fill(token, (byte) 0);
        }
    }
}
