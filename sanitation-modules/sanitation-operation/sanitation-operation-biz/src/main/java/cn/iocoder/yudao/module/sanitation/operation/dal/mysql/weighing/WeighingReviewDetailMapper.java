package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.weighing;

import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.weighing.WeighingReviewDetailDO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface WeighingReviewDetailMapper {
    @Insert("""
            INSERT INTO sanitation_weighing_review_detail
              (tenant_id, project_id, weighing_id, review_id, weighing_detail_id, detail_no, reviewed_net_weight,
               attribution_state, producer_id, service_point_id, producer_name_snapshot,
               service_point_name_snapshot, attribution_origin, creator, updater)
            VALUES (#{d.tenantId}, #{d.projectId}, #{d.weighingId}, #{d.reviewId}, #{d.weighingDetailId}, #{d.detailNo},
                    #{d.reviewedNetWeight}, #{d.attributionState}, #{d.producerId}, #{d.servicePointId},
                    #{d.producerNameSnapshot}, #{d.servicePointNameSnapshot}, #{d.attributionOrigin},
                    #{actor}, #{actor})
            """)
    int insert(@Param("d") WeighingReviewDetailDO row, @Param("actor") String actor);

    @Select("""
            SELECT * FROM sanitation_weighing_review_detail
            WHERE tenant_id=#{tenant} AND project_id=#{project} AND weighing_id=#{weighing}
              AND review_id=#{review} AND deleted=0 ORDER BY detail_no
            """)
    List<WeighingReviewDetailDO> details(@Param("tenant") long tenant, @Param("project") long project,
                                       @Param("weighing") long weighing, @Param("review") long review);
}
