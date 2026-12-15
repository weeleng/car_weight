package cn.iocoder.yudao.module.sanitation.event.dal.dataobject.ingest;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("sanitation_ingest_event")
public class IngestEventDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private byte[] issuer;
    private byte[] deviceUid;
    private BigDecimal epoch;
    private BigDecimal eventSeq;
    private byte[] rawPayload;
    private byte[] payloadSha256;
    private Integer apiMajor;
    private byte[] messageVersion;
    private byte[] deviceEventVersion;
    // These two SQL calendar values use UTC. The device value may be null.
    private LocalDateTime deviceEventTime;
    private LocalDateTime serverObservedTime;
    private Long terminalId;
    private Long sourceGrantId;
    private Long projectId;
    private Long vehicleId;
    private Long credentialVersion;
    private Long grantVersion;
}
