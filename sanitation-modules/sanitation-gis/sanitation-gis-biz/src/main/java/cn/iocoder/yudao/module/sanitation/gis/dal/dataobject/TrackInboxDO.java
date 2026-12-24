package cn.iocoder.yudao.module.sanitation.gis.dal.dataobject;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sanitation_track_inbox")
public class TrackInboxDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long sourceEventId;
    private Long projectId;
    private Long vehicleId;
    private Integer sourceKind;
    private byte[] sourceSha256;
    private LocalDateTime receivedAt;
    private LocalDateTime capturedAt;
    private Integer outcome;
    private String reasonCode;
}
