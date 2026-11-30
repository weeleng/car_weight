package lab.vwcp;

import java.security.GeneralSecurityException;
import java.security.PublicKey;
import java.util.HashMap;
import java.util.Map;

/** Authority-side lab model for issuance and historical acceptance; never uses device wall clock. */
final class Grants {
    private record Credential(String issuer, String board, int version) {}
    private record Grant(String tenant, PublicKey key, boolean active) {}
    private record Commitment(String tenant, Credential credential, byte[] digest) {}
    private final Map<Credential, Grant> grants = new HashMap<>();
    private final Map<String, Commitment> history = new HashMap<>();

    void register(byte[] issuer, byte[] board, int version, String tenant, PublicKey key) {
        Credential credential = credential(issuer, board, version);
        Wire.require(!grants.containsKey(credential), "ALREADY_REGISTERED");
        grants.put(credential, new Grant(tenant, key, true));
    }

    void revoke(byte[] issuer, byte[] board, int version) {
        Credential credential = credential(issuer, board, version);
        Grant previous = grants.get(credential);
        Wire.require(previous != null, "UNKNOWN_CREDENTIAL");
        grants.put(credential, new Grant(previous.tenant, previous.key, false));
    }

    void recordTrustedHistory(Handoff.Event event, int version, String tenant) throws GeneralSecurityException {
        Credential credential = credential(event.id().domain(), event.id().board(), version);
        Grant grant = grants.get(credential);
        Wire.require(grant != null && grant.active && grant.tenant.equals(tenant) && event.verifies(grant.key),
                "HISTORY_DENIED");
        Commitment commitment = new Commitment(tenant, credential, event.digest());
        Commitment prior = history.putIfAbsent(event.id().key(), commitment);
        Wire.require(prior == null || (prior.tenant.equals(tenant) && prior.credential.equals(credential)
                && java.security.MessageDigest.isEqual(prior.digest, commitment.digest)), "HISTORY_CONFLICT");
    }

    boolean authorized(Handoff.Event event, int version, String tenant) throws GeneralSecurityException {
        Credential credential = credential(event.id().domain(), event.id().board(), version);
        Grant grant = grants.get(credential);
        if (grant == null || !grant.tenant.equals(tenant) || !event.verifies(grant.key)) return false;
        Commitment prior = history.get(event.id().key());
        if (prior != null) {
            return prior.tenant.equals(tenant) && prior.credential.equals(credential)
                    && java.security.MessageDigest.isEqual(prior.digest, event.digest());
        }
        return grant.active;
    }

    private static Credential credential(byte[] issuer, byte[] board, int version) {
        var hex = java.util.HexFormat.of();
        return new Credential(hex.formatHex(issuer), hex.formatHex(board), version);
    }
}
