package cn.iocoder.yudao.module.sanitation.event.dal.mysql.ingest;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.event.dal.dataobject.ingest.IngestOutboxDO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import java.time.LocalDateTime;

@Mapper
public interface IngestOutboxMapper extends BaseMapperX<IngestOutboxDO> {
    default IngestOutboxDO findMessage(long tenantId, long eventId, byte[] type) {
        return selectOne(Wrappers.<IngestOutboxDO>lambdaQuery()
                .select(IngestOutboxDO::getId, IngestOutboxDO::getEventId, IngestOutboxDO::getTenantId,
                        IngestOutboxDO::getMessageType, IngestOutboxDO::getMessagePayload, IngestOutboxDO::getStatus)
                .eq(IngestOutboxDO::getTenantId, tenantId)
                .eq(IngestOutboxDO::getEventId, eventId)
                .eq(IngestOutboxDO::getMessageType, type));
    }

    @Select("""
            SELECT * FROM sanitation_ingest_outbox
            WHERE tenant_id=#{tenantId} AND deleted=0 AND message_type=_binary'ORIGINAL_INGESTED'
              AND ((status IN ('PENDING','RETRY') AND (next_retry_at IS NULL OR next_retry_at<=#{now}))
                   OR (status='CLAIMED' AND claim_until<=#{now}))
            ORDER BY id LIMIT 1 FOR UPDATE SKIP LOCKED
            """)
    IngestOutboxDO lockCandidate(@Param("tenantId") long tenantId, @Param("now") LocalDateTime now);

    @Update("""
            UPDATE sanitation_ingest_outbox SET status='CLAIMED', claim_token=#{token}, claim_until=#{leaseUntil},
                attempt_count=attempt_count+1, update_time=UTC_TIMESTAMP()
            WHERE tenant_id=#{tenantId} AND id=#{id} AND deleted=0
            """)
    int claim(@Param("tenantId") long tenantId, @Param("id") long id, @Param("token") byte[] token,
              @Param("leaseUntil") LocalDateTime leaseUntil);

    @Update("""
            UPDATE sanitation_ingest_outbox SET status=#{status}, next_retry_at=#{nextRetry},
                published_at=#{publishedAt}, last_error_code=#{error}, claim_token=NULL, claim_until=NULL,
                update_time=UTC_TIMESTAMP()
            WHERE tenant_id=#{tenantId} AND id=#{id} AND deleted=0 AND status='CLAIMED'
              AND claim_token=#{token} AND claim_until>#{now}
            """)
    int finish(@Param("tenantId") long tenantId, @Param("id") long id, @Param("token") byte[] token,
               @Param("now") LocalDateTime now, @Param("status") String status,
               @Param("nextRetry") LocalDateTime nextRetry, @Param("publishedAt") LocalDateTime publishedAt,
               @Param("error") String error);

    @Update("""
            UPDATE sanitation_ingest_outbox SET status='FAILED', last_error_code='ATTEMPTS_EXHAUSTED',
                claim_token=NULL, claim_until=NULL, update_time=UTC_TIMESTAMP()
            WHERE tenant_id=#{tenantId} AND id=#{id} AND deleted=0
            """)
    int exhaust(@Param("tenantId") long tenantId, @Param("id") long id);
}
