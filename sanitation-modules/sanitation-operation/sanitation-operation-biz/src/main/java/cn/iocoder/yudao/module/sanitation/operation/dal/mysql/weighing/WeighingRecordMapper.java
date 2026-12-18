package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.weighing;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.weighing.WeighingRecordDO;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Map;

@Mapper
public interface WeighingRecordMapper extends BaseMapperX<WeighingRecordDO> {
    @Select("""
            <script>
            SELECT COUNT(*) AS record_count,
                   CASE WHEN COUNT(*) = COUNT(attributed_net)
                        THEN COALESCE(SUM(attributed_net), 0) END AS net_total,
                   COALESCE(SUM(CASE WHEN measurement_status = 'CONFIRMED' THEN 1 ELSE 0 END), 0) AS confirmed_count
            FROM (
                SELECT measurement_status,
                       CASE WHEN weighing_mode IN ('SINGLE_BIN', 'DOUBLE_BIN_INDEPENDENT') THEN
                           (SELECT CASE
                               WHEN sanitation_weighing_record.weighing_mode = 'SINGLE_BIN' AND COUNT(*) = 1
                                   THEN COALESCE(MAX(d.net_weight), sanitation_weighing_record.net_weight)
                               WHEN sanitation_weighing_record.weighing_mode = 'DOUBLE_BIN_INDEPENDENT'
                                   AND COUNT(*) = COUNT(d.net_weight) THEN SUM(d.net_weight)
                               END
                            FROM sanitation_weighing_detail d
                            WHERE d.tenant_id = sanitation_weighing_record.tenant_id
                              AND d.weighing_id = sanitation_weighing_record.id AND d.deleted = 0
                            <if test="producerId != null">AND d.producer_id = #{producerId}</if>
                            <if test="servicePointId != null">AND d.service_point_id = #{servicePointId}</if>)
                       END AS attributed_net
                FROM sanitation_weighing_record ${ew.customSqlSegment}
            ) scoped
            </script>
            """)
    Map<String, Object> selectAttributionSummary(@Param(Constants.WRAPPER) Wrapper<WeighingRecordDO> scope,
                                                  @Param("producerId") Long producerId,
                                                  @Param("servicePointId") Long servicePointId);
}
