package cn.iocoder.yudao.module.sanitation.operation.api;

import java.time.LocalDate;
import java.util.List;

/** Read-only operation facts used by the ENG-002G-22 exception center. */
public interface OperationExceptionSourceApi {

    enum SourceType { WEIGHING, TASK, TASK_POINT, DELIVERY }

    record SourceKey(long projectId, SourceType sourceType, long sourceId, String exceptionType) {}

    record CandidateQuery(long projectId, SourceType sourceType, LocalDate from, LocalDate to,
                          int pageNo, int pageSize) {}

    /**
     * A current source candidate. sourceSnapshot is the canonical UTF-8/LF JSON whose
     * SHA-256 is canonicalDigest; it contains only stable source facts and no private data.
     */
    record Candidate(SourceKey key, String sourceVersion, String sourceBusinessTime,
                     String observedBasis, String canonicalDigest, String sourceSnapshot) {}

    record CandidatePage(long total, List<Candidate> rows) {
        public CandidatePage {
            rows = List.copyOf(rows);
        }
    }

    CandidatePage readPage(CandidateQuery query);

    /** Resolve a candidate at registration time without list time-range filtering; null if not currently abnormal. */
    Candidate resolve(SourceKey key);
}
