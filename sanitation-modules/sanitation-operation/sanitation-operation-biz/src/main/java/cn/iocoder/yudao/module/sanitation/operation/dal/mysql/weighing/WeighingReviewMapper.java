package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.weighing;

import cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing.vo.WeighingReviewPageReqVO.Criteria;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.weighing.WeighingReviewDO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Mapper
public interface WeighingReviewMapper {
    String HEADER_SCOPE = """
            FROM sanitation_weighing_review
            WHERE tenant_id=#{tenant} AND project_id=#{project} AND weighing_id=#{weighing} AND deleted=0
            """;
    String MEASUREMENT = "(w.measurement_status IS NULL OR w.measurement_status != 'CONFIRMED' OR w.net_weight IS NULL OR w.net_weight &lt; 0)";
    String TIME = "(w.occurred_at IS NULL OR w.time_quality IS NULL OR w.time_quality != 'VERIFIED_DEVICE_TIME' OR w.vehicle_history_id IS NULL)";
    String ATTRIBUTION = """
            (NOT EXISTS (SELECT 1 FROM sanitation_weighing_detail d
                WHERE d.tenant_id=w.tenant_id AND d.weighing_id=w.id AND d.deleted=0)
             OR EXISTS (SELECT 1 FROM sanitation_weighing_detail d
                WHERE d.tenant_id=w.tenant_id AND d.weighing_id=w.id AND d.deleted=0
                AND (d.attribution_status IS NULL OR d.attribution_status != 'RESOLVED')))
            """;
    String UNALLOCATABLE = "(w.weighing_mode IN ('UNKNOWN','DOUBLE_BIN_AGGREGATE'))";
    String ACCEPTED = "(v.decision IN ('CONFIRMED','CORRECTED'))";
    String UNRESOLVED = """
            (NOT EXISTS (SELECT 1 FROM sanitation_weighing_review_detail rd
                    WHERE rd.tenant_id=w.tenant_id AND rd.project_id=w.project_id AND rd.weighing_id=w.id
                      AND rd.review_id=v.id AND rd.deleted=0)
            OR EXISTS (SELECT 1 FROM sanitation_weighing_review_detail rd
                    WHERE rd.tenant_id=w.tenant_id AND rd.project_id=w.project_id AND rd.weighing_id=w.id
                      AND rd.review_id=v.id AND rd.deleted=0 AND rd.attribution_state='UNRESOLVED'))
            """;
    String FROM = """
            FROM sanitation_weighing_record w
            LEFT JOIN sanitation_weighing_review v
                ON v.tenant_id=w.tenant_id AND v.project_id=w.project_id AND v.weighing_id=w.id AND v.deleted=0
                AND v.revision=(SELECT MAX(last_version.revision) FROM sanitation_weighing_review last_version
                    WHERE last_version.tenant_id=w.tenant_id AND last_version.project_id=w.project_id
                        AND last_version.weighing_id=w.id AND last_version.deleted=0)
            WHERE w.tenant_id=#{tenant} AND w.deleted=0 AND w.project_id IN
            <foreach collection="projects" item="project" open="(" separator="," close=")">#{project}</foreach>
            <if test="id != null">AND w.id=#{id}</if>
            <if test="c.projectId != null">AND w.project_id=#{c.projectId}</if>
            <if test="c.vehicleId != null">AND w.vehicle_id=#{c.vehicleId}</if>
            <if test="c.fromUtc != null">AND w.received_at &gt;= #{c.fromUtc}</if>
            <if test="c.toUtc != null">AND w.received_at &lt; #{c.toUtc}</if>
            <if test="c.status != null">AND COALESCE(v.decision,'PENDING')=#{c.status}</if>
            """
            + "<if test=\"c.exception == 'MEASUREMENT'\">AND " + MEASUREMENT + "</if>"
            + "<if test=\"c.exception == 'TIME_OR_VEHICLE'\">AND " + TIME + "</if>"
            + "<if test=\"c.exception == 'ATTRIBUTION'\">AND " + ATTRIBUTION + "</if>"
            + "<if test=\"c.exception == 'UNALLOCATABLE'\">AND " + UNALLOCATABLE + "</if>";

    @Select("<script>SELECT w.id,w.source_event_id,w.project_id,w.vehicle_id,w.occurred_at,w.source_record_at,"
            + "w.received_at,w.time_quality,w.vehicle_history_id,w.project_name_snapshot,w.vehicle_plate_snapshot,"
            + "w.waste_type,w.weighing_mode,w.measurement_status,w.gross_weight,w.tare_weight,w.net_weight,"
            + MEASUREMENT + " AS measurement_problem," + TIME + " AS time_problem,"
            + ATTRIBUTION + " AS attribution_problem," + UNALLOCATABLE + " AS unallocatable,"
            + "v.revision,COALESCE(v.decision,'PENDING') AS review_status,v.reviewed_net_weight "
            + FROM + " ORDER BY w.received_at DESC,w.id DESC LIMIT #{c.limit} OFFSET #{c.offset}</script>")
    List<WeighingReviewDO.Row> rows(@Param("tenant") long tenant, @Param("projects") Set<Long> projects,
                                   @Param("c") Criteria filter, @Param("id") Long id);

    @Select("<script>SELECT COUNT(*) " + FROM + "</script>")
    long count(@Param("tenant") long tenant, @Param("projects") Set<Long> projects,
               @Param("c") Criteria filter, @Param("id") Long id);

    @Select("<script>SELECT COUNT(*) AS record_count,"
            + "COALESCE(SUM(v.id IS NULL),0) AS pending_count,"
            + "COALESCE(SUM(v.decision='CONFIRMED'),0) AS confirmed_count,"
            + "COALESCE(SUM(v.decision='CORRECTED'),0) AS corrected_count,"
            + "COALESCE(SUM(v.decision='EXCLUDED'),0) AS excluded_count,"
            + "COALESCE(SUM(v.decision='NEEDS_EVIDENCE'),0) AS needs_evidence_count,"
            + "COALESCE(SUM(" + ACCEPTED + "),0) AS accepted_count,"
            + "COALESCE(SUM(CASE WHEN " + ACCEPTED + " THEN v.reviewed_net_weight END),0) AS effective_net_weight,"
            + "COALESCE(SUM(" + ACCEPTED + " AND " + UNALLOCATABLE + "),0) AS unallocatable_accepted_count,"
            + "COALESCE(SUM(" + ACCEPTED + " AND " + UNRESOLVED + "),0) AS unresolved_accepted_count "
            + FROM + "</script>")
    Map<String, Object> summary(@Param("tenant") long tenant, @Param("projects") Set<Long> projects,
                                @Param("c") Criteria filter, @Param("id") Long id);

    @Select("SELECT * " + HEADER_SCOPE + " ORDER BY revision DESC LIMIT 1")
    WeighingReviewDO latest(@Param("tenant") long tenant, @Param("project") long project, @Param("weighing") long weighing);

    @Select("SELECT * " + HEADER_SCOPE + " AND request_id=#{requestId}")
    WeighingReviewDO request(@Param("tenant") long tenant, @Param("project") long project,
                             @Param("weighing") long weighing, @Param("requestId") String requestId);

    @Select("SELECT COUNT(*) " + HEADER_SCOPE)
    long historyCount(@Param("tenant") long tenant, @Param("project") long project, @Param("weighing") long weighing);

    @Select("SELECT * " + HEADER_SCOPE + " ORDER BY revision DESC LIMIT #{limit} OFFSET #{offset}")
    List<WeighingReviewDO> history(@Param("tenant") long tenant, @Param("project") long project,
                                   @Param("weighing") long weighing, @Param("offset") long offset, @Param("limit") int limit);

    @Select("SELECT UTC_TIMESTAMP(3)")
    LocalDateTime databaseTime();

    @Options(useGeneratedKeys = true, keyProperty = "id")
    @Insert("""
            INSERT INTO sanitation_weighing_review
              (tenant_id,project_id,weighing_id,revision,request_id,request_sha256,decision,reviewed_net_weight,
               reason,evidence_ref,reviewer_user_id,reviewed_at,creator,updater)
            VALUES (#{tenantId},#{projectId},#{weighingId},#{revision},#{requestId},#{requestSha256},#{decision},
                    #{reviewedNetWeight},#{reason},#{evidenceRef},#{reviewerUserId},#{reviewedAt},
                    CAST(#{reviewerUserId} AS CHAR),CAST(#{reviewerUserId} AS CHAR))
            """)
    int insert(WeighingReviewDO row);
}
