package cn.iocoder.yudao.module.sanitation.event.api.ingest;

import cn.iocoder.yudao.module.sanitation.event.api.ingest.dto.IngestEventDTO;

import java.util.Optional;

public interface IngestEventApi {
    /** Requires the same active trusted tenant context as the caller. */
    Optional<IngestEventDTO> findCommitted(long tenantId, long sourceEventId);
}
