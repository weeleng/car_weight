package cn.iocoder.yudao.module.sanitation.event.dal.dataobject.ingest;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("sanitation_ingest_outbox")
public class IngestOutboxDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long eventId;
    private byte[] messageType;
    private String status;
    private byte[] messagePayload;
    private Integer attemptCount;
    private LocalDateTime nextRetryAt;
    private byte[] claimToken;
    private LocalDateTime claimUntil;
    private LocalDateTime publishedAt;
    private String lastErrorCode;
}
