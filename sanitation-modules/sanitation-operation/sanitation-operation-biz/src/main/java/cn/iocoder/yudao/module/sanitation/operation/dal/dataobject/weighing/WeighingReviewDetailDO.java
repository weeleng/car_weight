package cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.weighing;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class WeighingReviewDetailDO {
    private Long id;
    private Long tenantId;
    private Long projectId;
    private Long weighingId;
    private Long reviewId;
    private Long weighingDetailId;
    private int detailNo;
    private BigDecimal reviewedNetWeight;
    private String attributionState;
    private Long producerId;
    private Long servicePointId;
    private String producerNameSnapshot;
    private String servicePointNameSnapshot;
    private String attributionOrigin;
}
