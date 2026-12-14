package cn.iocoder.yudao.module.sanitation.ingress.core;

import cn.iocoder.yudao.module.sanitation.auth.core.AuthenticationRejected;
import cn.iocoder.yudao.module.sanitation.auth.core.AuthenticationResult;
import cn.iocoder.yudao.module.sanitation.auth.core.AuthenticationSuccess;
import cn.iocoder.yudao.module.sanitation.auth.core.AuthorizationDenied;
import cn.iocoder.yudao.module.sanitation.auth.core.AuthorizationGranted;
import cn.iocoder.yudao.module.sanitation.auth.core.AuthorizationResult;
import cn.iocoder.yudao.module.sanitation.auth.core.IngressAuthorizer;
import cn.iocoder.yudao.module.sanitation.auth.core.TerminalAuthenticator;
import cn.iocoder.yudao.module.sanitation.auth.core.TrustedIngressContext;
import cn.iocoder.yudao.module.sanitation.common.http.ProtocolVersions;
import cn.iocoder.yudao.module.sanitation.common.http.SourceEventComparator;
import cn.iocoder.yudao.module.sanitation.common.http.SourceEventId;
import cn.iocoder.yudao.module.sanitation.common.http.SourceEventOriginal;
import cn.iocoder.yudao.module.sanitation.http.codec.JsonCodecException;
import cn.iocoder.yudao.module.sanitation.http.codec.OriginalPayload;
import cn.iocoder.yudao.module.sanitation.http.codec.TerminalJsonCodec;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import static cn.iocoder.yudao.module.sanitation.ingress.core.IngressRejectionReason.*;

/** Orchestrates an isolated evaluation; the reference comes from the trusted caller. */
public final class IngressOrchestrator {
    private final TerminalAuthenticator authenticator;
    private final TerminalJsonCodec codec;
    private final IngressAuthorizer authorizer;
    private final SourceScopeVerifier sourceVerifier;
    private final IngressVersionPolicy versionPolicy;
    private final IngressLimits limits;
    private final Clock clock;
    private final PersistenceSourceScopeVerifier persistenceVerifier;

    public IngressOrchestrator(TerminalAuthenticator authenticator, TerminalJsonCodec codec,
                              IngressAuthorizer authorizer, SourceScopeVerifier sourceVerifier,
                              IngressVersionPolicy versionPolicy, IngressLimits limits, Clock clock) {
        this(authenticator, codec, authorizer, sourceVerifier, versionPolicy, limits, clock, null);
    }

    public IngressOrchestrator(TerminalAuthenticator authenticator, TerminalJsonCodec codec,
                              IngressAuthorizer authorizer, SourceScopeVerifier sourceVerifier,
                              IngressVersionPolicy versionPolicy, IngressLimits limits, Clock clock,
                              PersistenceSourceScopeVerifier persistenceVerifier) {
        this.authenticator = Objects.requireNonNull(authenticator);
        this.codec = Objects.requireNonNull(codec);
        this.authorizer = Objects.requireNonNull(authorizer);
        this.sourceVerifier = Objects.requireNonNull(sourceVerifier);
        this.versionPolicy = Objects.requireNonNull(versionPolicy);
        this.limits = Objects.requireNonNull(limits);
        this.clock = Objects.requireNonNull(clock);
        this.persistenceVerifier = persistenceVerifier;
    }

    public IngressResult evaluate(IngressInput input, Optional<SourceEventOriginal> reference) {
        return evaluate(input, reference, null);
    }

    public PersistenceVerificationResult verifyForPersistence(IngressInput input) {
        if (persistenceVerifier == null) {
            return PersistenceVerificationResult.refused(new IngressUnavailable(SOURCE_SCOPE_UNAVAILABLE));
        }
        var accepted = new VerifiedIngressEvent[1];
        IngressResult result = evaluate(input, Optional.empty(), (context, event, versions, observedAt) -> {
            var scope = persistenceVerifier.verify(context, event, versions);
            if (scope.isEmpty()) return new IngressRejected(SOURCE_SCOPE_DENIED);
            if (!context.permits(context.scope(), clock.instant())) {
                return new IngressRejected(CONTEXT_EXPIRED_OR_MISMATCHED);
            }
            accepted[0] = new VerifiedIngressEvent(event, versions, context.terminal(), scope.get(), observedAt,
                    VerifiedIngressEvent::unsupportedDeviceTime);
            return new IsolatedEvaluation(IsolatedRelation.NO_REFERENCE);
        });
        return accepted[0] == null ? PersistenceVerificationResult.refused(result)
                : PersistenceVerificationResult.verified(accepted[0]);
    }

    @FunctionalInterface
    private interface AfterVerification {
        IngressResult complete(TrustedIngressContext context, SourceEventOriginal event, ProtocolVersions versions,
                               Instant observedAt);
    }

    private IngressResult evaluate(IngressInput input, Optional<SourceEventOriginal> reference,
                                  AfterVerification afterVerification) {
        if (input == null || reference == null) {
            return new IngressRejected(INVALID_INPUT);
        }
        synchronized (input) {
            if (input.closed()) {
                return new IngressRejected(INPUT_CLOSED);
            }
            if (!input.complete()) {
                return new IngressRejected(INVALID_INPUT);
            }
            if (!input.fits(limits)) {
                return new IngressRejected(INPUT_LIMIT_EXCEEDED);
            }
            return evaluateOpenInput(input, reference, afterVerification,
                    afterVerification == null ? null : clock.instant());
        }
    }

    private IngressResult evaluateOpenInput(IngressInput input, Optional<SourceEventOriginal> reference,
                                           AfterVerification afterVerification, Instant observedAt) {
        AuthenticationResult authentication;
        try (var credential = input.openCredential()) {
            authentication = authenticator.authenticate(credential);
        } catch (RuntimeException failure) {
            return new IngressUnavailable(AUTHENTICATION_UNAVAILABLE);
        }
        if (!(authentication instanceof AuthenticationSuccess success)) {
            return authentication instanceof AuthenticationRejected
                    ? new IngressRejected(AUTHENTICATION_REJECTED) : new IngressUnavailable(AUTHENTICATION_UNAVAILABLE);
        }

        ProtocolVersions versions;
        try {
            versions = codec.read(input.versions(), ProtocolVersions.class);
        } catch (JsonCodecException failure) {
            return new IngressRejected(INVALID_FOUNDATION_JSON);
        } catch (RuntimeException failure) {
            return new IngressUnavailable(INTERNAL_UNAVAILABLE);
        }
        try {
            if (!versionPolicy.supports(versions)) {
                return new IngressRejected(UNSUPPORTED_VERSION);
            }
        } catch (RuntimeException failure) {
            return new IngressUnavailable(VERSION_POLICY_UNAVAILABLE);
        }

        SourceEventOriginal event;
        try {
            var identity = codec.read(input.identity(), SourceEventId.class);
            var payload = codec.read(input.original(), OriginalPayload.class);
            if (payload.original().copyBytes().length > limits.maxOriginalBytes()) {
                return new IngressRejected(INPUT_LIMIT_EXCEEDED);
            }
            event = new SourceEventOriginal(identity, payload.original(), payload.digest());
        } catch (JsonCodecException failure) {
            return new IngressRejected(INVALID_FOUNDATION_JSON);
        } catch (RuntimeException failure) {
            return new IngressUnavailable(INTERNAL_UNAVAILABLE);
        }

        AuthorizationResult authorization;
        try {
            authorization = authorizer.authorize(success.terminal(), input.scope());
        } catch (RuntimeException failure) {
            return new IngressUnavailable(AUTHORIZATION_UNAVAILABLE);
        }
        if (!(authorization instanceof AuthorizationGranted grant)) {
            return authorization instanceof AuthorizationDenied
                    ? new IngressRejected(AUTHORIZATION_DENIED) : new IngressUnavailable(AUTHORIZATION_UNAVAILABLE);
        }

        SourceScopeVerification source;
        try {
            source = sourceVerifier.verify(grant.context(), event, versions);
        } catch (RuntimeException failure) {
            return new IngressUnavailable(SOURCE_SCOPE_UNAVAILABLE);
        }
        if (source != SourceScopeVerification.MATCHED) {
            return source == SourceScopeVerification.DENIED
                    ? new IngressRejected(SOURCE_SCOPE_DENIED) : new IngressUnavailable(SOURCE_SCOPE_UNAVAILABLE);
        }

        try {
            IsolatedRelation relation = IsolatedRelation.NO_REFERENCE;
            if (reference.isPresent()) {
                switch (SourceEventComparator.compare(event, reference.get())) {
                    case SAME_EVENT_SAME_ORIGINAL -> relation = IsolatedRelation.SAME_ORIGINAL;
                    case DIFFERENT_EVENT_ID -> relation = IsolatedRelation.DIFFERENT_EVENT_ID;
                    case SAME_ID_DIFFERENT_ORIGINAL -> { return new IngressRejected(IDENTITY_CONFLICT); }
                }
            }
            if (input.closed()) {
                return new IngressRejected(INPUT_CLOSED);
            }
            if (!grant.context().permits(input.scope(), clock.instant())) {
                return new IngressRejected(CONTEXT_EXPIRED_OR_MISMATCHED);
            }
            return afterVerification == null ? new IsolatedEvaluation(relation)
                    : afterVerification.complete(grant.context(), event, versions, observedAt);
        } catch (RuntimeException failure) {
            return new IngressUnavailable(INTERNAL_UNAVAILABLE);
        }
    }
}
