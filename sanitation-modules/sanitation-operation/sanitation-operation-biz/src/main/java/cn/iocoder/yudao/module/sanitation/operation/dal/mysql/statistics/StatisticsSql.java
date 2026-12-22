package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.statistics;

import java.util.Map;

import static cn.iocoder.yudao.module.sanitation.operation.dal.mysql.statistics.CollectionStatisticsMapper.View;

public final class StatisticsSql {
    private static final String TRUSTED =
            "(w.occurred_at IS NOT NULL AND COALESCE(w.time_quality,'')='VERIFIED_DEVICE_TIME' AND w.vehicle_history_id IS NOT NULL)";
    private static final String ALLOCATABLE = "('SINGLE_BIN','DOUBLE_BIN_INDEPENDENT')";
    private static final String TOTAL_ONLY = "('DOUBLE_BIN_AGGREGATE','UNKNOWN')";
    private static final String SOURCE = """
            WITH latest AS (
              SELECT w.*, COALESCE(w.waste_type,'UNKNOWN') AS waste,
                  v.id AS review_id, v.revision, COALESCE(v.decision,'PENDING') AS review_state,
                  IF(v.decision IN ('CONFIRMED','CORRECTED'),1,0) AS accepted,
                  CASE WHEN v.decision IN ('CONFIRMED','CORRECTED') THEN v.reviewed_net_weight END AS kg,
                  %s AS trusted
              FROM sanitation_weighing_record w
              LEFT JOIN sanitation_weighing_review v ON v.tenant_id=w.tenant_id AND v.project_id=w.project_id
                  AND v.weighing_id=w.id AND v.deleted=0 AND v.revision=(
                    SELECT MAX(h.revision) FROM sanitation_weighing_review h
                    WHERE h.tenant_id=w.tenant_id AND h.project_id=w.project_id AND h.weighing_id=w.id AND h.deleted=0)
              WHERE w.tenant_id=#{f.tenant} AND w.deleted=0
                <choose>
                  <when test="f.projects != null and f.projects.size() > 0">
                    AND w.project_id IN
                    <foreach collection="f.projects" item="id" open="(" separator="," close=")">#{id}</foreach>
                  </when>
                  <otherwise>AND 1=0</otherwise>
                </choose>
                <if test="f.vehicle != null">AND w.vehicle_id=#{f.vehicle}</if>
                <if test="f.waste != null">AND COALESCE(w.waste_type,'UNKNOWN')=#{f.waste}</if>
                AND (%s)
            ), detail_fact AS (
              SELECT l.id AS weighing_id, l.project_id,l.tenant_id,l.vehicle_id,l.occurred_at,l.waste,
                     l.revision,l.review_state,r.weighing_detail_id,r.detail_no,r.reviewed_net_weight AS kg,
                     r.producer_id,r.service_point_id,r.producer_name_snapshot,r.service_point_name_snapshot,
                     (r.attribution_state='CONFIRMED' AND r.producer_id IS NOT NULL AND r.producer_id>0) AS assigned,
                     (d.identification_status='VERIFIED' AND d.normalized_identification_value IS NOT NULL) AS rfid
              FROM latest l
              JOIN sanitation_weighing_review_detail r ON r.tenant_id=l.tenant_id AND r.project_id=l.project_id
                 AND r.weighing_id=l.id AND r.review_id=l.review_id AND r.deleted=0
              JOIN sanitation_weighing_detail d ON d.tenant_id=l.tenant_id AND d.weighing_id=l.id
                 AND d.id=r.weighing_detail_id AND d.deleted=0
              WHERE l.accepted=1 AND l.weighing_mode IN %s
            ), raw_counts AS (
              SELECT l.tenant_id,l.project_id,l.id,
                     COUNT(d.id) AS detail_count,
                     SUM(IF(d.identification_status='VERIFIED' AND d.normalized_identification_value IS NOT NULL,1,0)) AS rfid_count
              FROM latest l
              LEFT JOIN sanitation_weighing_detail d ON d.tenant_id=l.tenant_id AND d.weighing_id=l.id AND d.deleted=0
              GROUP BY l.tenant_id,l.project_id,l.id
            ), detail_sum AS (
              SELECT tenant_id,project_id,weighing_id,COUNT(*) AS detail_count,COUNT(kg) AS weighted_count,
                  COALESCE(SUM(CASE WHEN assigned=1 THEN kg END),0) AS assigned_kg,
                  COALESCE(SUM(CASE WHEN assigned=0 THEN kg END),0) AS unassigned_kg
              FROM detail_fact GROUP BY tenant_id,project_id,weighing_id
            ), reckoned AS (
              SELECT l.*,r.detail_count AS raw_detail_count,r.rfid_count,
                COALESCE(s.assigned_kg,0) AS assigned_kg, COALESCE(s.unassigned_kg,0) AS unassigned_kg,
                IF(l.accepted=1 AND l.weighing_mode IN %s,COALESCE(l.kg,0),0) AS unallocatable_kg,
                CASE WHEN l.accepted=0 THEN 0
                  WHEN l.kg IS NULL OR l.weighing_mode NOT IN ('SINGLE_BIN','DOUBLE_BIN_INDEPENDENT','DOUBLE_BIN_AGGREGATE','UNKNOWN') THEN 1
                  WHEN l.weighing_mode IN %s AND (
                    IF(l.weighing_mode='SINGLE_BIN',1,2) != r.detail_count
                    OR COALESCE(s.detail_count,0) != r.detail_count OR s.weighted_count != s.detail_count
                    OR l.kg != COALESCE(s.assigned_kg,0)+COALESCE(s.unassigned_kg,0)) THEN 1
                  ELSE 0 END AS conservation_error
              FROM latest l JOIN raw_counts r ON r.tenant_id=l.tenant_id AND r.project_id=l.project_id AND r.id=l.id
              LEFT JOIN detail_sum s ON s.tenant_id=l.tenant_id AND s.project_id=l.project_id AND s.weighing_id=l.id
            )
            """;

    private static final String OCCURRED = "w.occurred_at &gt;= #{f.fromUtc} AND w.occurred_at &lt; #{f.toUtc}";
    private static final String RECEIVED = "w.received_at &gt;= #{f.fromUtc} AND w.received_at &lt; #{f.toUtc}";
    private static final String NORMAL = TRUSTED+" AND "+OCCURRED;
    private static final String QUALITY_SCOPE = "("+NORMAL+") OR (NOT "+TRUSTED+" AND "+RECEIVED+")";
    private static final String DETAILS = """
            FROM detail_fact
            WHERE assigned=1 AND kg IS NOT NULL
              <if test="f.producer != null">AND producer_id=#{f.producer}</if>
              <if test="f.servicePoint != null">AND service_point_id=#{f.servicePoint}</if>
            """;
    private static final String WEIGHT = "CASE WHEN COUNT(*)=0 THEN 0 ELSE SUM(kg) END";
    private static final String OVERVIEW = """
            SELECT COUNT(*) recordCount, COALESCE(SUM(accepted),0) effectiveCount,
                   COUNT(DISTINCT vehicle_id) vehicleCount, COALESCE(SUM(raw_detail_count),0) detailCount,
                   COALESCE(SUM(rfid_count),0) rfidDetailCount, %s effectiveKg,
                   (SELECT COUNT(DISTINCT producer_id) FROM detail_fact WHERE assigned=1 AND kg IS NOT NULL) producerCount,
                   COALESCE(SUM(assigned_kg),0) assignedKg, COALESCE(SUM(unassigned_kg),0) unassignedKg,
                   COALESCE(SUM(unallocatable_kg),0) unallocatableKg,
                   COALESCE(SUM(conservation_error),0) conservationErrorCount,
                   COALESCE(SUM(kg),0)-COALESCE(SUM(assigned_kg+unassigned_kg+unallocatable_kg),0) conservationDifferenceKg
            FROM reckoned
            """.formatted(WEIGHT);
    private static final String QUALITY = """
            SELECT COUNT(*) recordCount, COALESCE(SUM(NOT trusted),0) untrustedTimeCount,
              COALESCE(SUM(waste='UNKNOWN'),0) unknownWasteCount, COALESCE(SUM(review_state='PENDING'),0) pendingCount,
              COALESCE(SUM(review_state='CONFIRMED'),0) confirmedCount, COALESCE(SUM(review_state='CORRECTED'),0) correctedCount,
              COALESCE(SUM(review_state='EXCLUDED'),0) excludedCount, COALESCE(SUM(review_state='NEEDS_EVIDENCE'),0) needsEvidenceCount,
              COALESCE(SUM(accepted=1 AND weighing_mode IN ('UNKNOWN','DOUBLE_BIN_AGGREGATE')),0) unallocatableCount,
              COALESCE(SUM(accepted=1 AND weighing_mode IN ('SINGLE_BIN','DOUBLE_BIN_INDEPENDENT')
                 AND EXISTS (SELECT 1 FROM detail_fact a WHERE a.tenant_id=reckoned.tenant_id AND a.project_id=reckoned.project_id
                   AND a.weighing_id=reckoned.id AND a.assigned=0)),0) unresolvedCount,
              COALESCE(SUM(conservation_error),0) conservationErrorCount FROM reckoned
            """;
    private static final String PRODUCERS = """
            SELECT producer_id producerId, MIN(producer_name_snapshot) producerName,
                   COUNT(DISTINCT producer_name_snapshot)>1 multipleProducerNames,
                   CASE WHEN #{f.byServicePoint} THEN service_point_id END servicePointId,
                   CASE WHEN #{f.byServicePoint} THEN MIN(service_point_name_snapshot) END servicePointName,
                   CASE WHEN #{f.byServicePoint} THEN COUNT(DISTINCT service_point_name_snapshot)>1 ELSE 0 END multipleServicePointNames,
                   COUNT(DISTINCT weighing_id) recordCount, COUNT(*) detailCount,
                   COALESCE(SUM(rfid),0) rfidDetailCount, SUM(kg) effectiveKg,
                   MIN(revision) minRevision, MAX(revision) maxRevision
            """+DETAILS+" GROUP BY producer_id,servicePointId";
    private static final String PRODUCER_DETAILS = """
            SELECT weighing_id weighingId,project_id projectId,vehicle_id vehicleId,weighing_detail_id detailId,
                   detail_no detailNo,occurred_at occurredAt,waste wasteType,revision,review_state reviewStatus,
                   producer_id producerId,producer_name_snapshot producerName,
                   service_point_id servicePointId,service_point_name_snapshot servicePointName,kg effectiveKg
            """+DETAILS;
    private static final String VEHICLES = """
            SELECT vehicle_id vehicleId, MIN(vehicle_plate_snapshot) vehicleLabel,
                   COUNT(DISTINCT vehicle_plate_snapshot)>1 multipleVehicleLabels,waste wasteType,
                   COUNT(*) recordCount, SUM(accepted) effectiveCount, SUM(raw_detail_count) detailCount,
                   SUM(rfid_count) rfidDetailCount, SUM(kg) effectiveKg,
                   MIN(CASE WHEN accepted=1 THEN revision END) minRevision, MAX(CASE WHEN accepted=1 THEN revision END) maxRevision
            FROM reckoned GROUP BY vehicle_id,waste
            """;
    private static final String VEHICLE_DETAILS = """
            SELECT id weighingId,project_id projectId,vehicle_id vehicleId,vehicle_plate_snapshot vehicleLabel,
                   occurred_at occurredAt,waste wasteType,review_state reviewStatus,revision,kg effectiveKg,
                   raw_detail_count detailCount,rfid_count rfidDetailCount,weighing_mode weighingMode
            FROM reckoned
            """;

    private static final String BUCKETS = """
            , buckets AS (
               <foreach collection="f.buckets" item="b" separator=" UNION ALL ">
                    SELECT #{b.label} AS label, CAST(#{b.fromUtc} AS DATETIME(3)) AS starts,
                           CAST(#{b.toUtc} AS DATETIME(3)) AS ends
               </foreach>
            )
            """;

    private static final String TREND = """
            SELECT bucket.label period, COUNT(source.record_id) recordCount,
                CASE WHEN COUNT(source.record_id)=0 THEN 0 ELSE SUM(source.kg) END effectiveKg
            FROM buckets bucket LEFT JOIN (
                %s
            ) source ON source.occurred_at >= bucket.starts AND source.occurred_at &lt; bucket.ends
            GROUP BY bucket.label ORDER BY bucket.label
            """;

    public String select(Map<String, ?> parameters) {
        View view = (View) parameters.get("view");
        String scope = SOURCE.formatted(TRUSTED, view == View.QUALITY ? QUALITY_SCOPE : NORMAL, ALLOCATABLE, TOTAL_ONLY, ALLOCATABLE);
        String sql = switch (view) {
            case OVERVIEW -> OVERVIEW;
            case QUALITY -> QUALITY;
            case WASTE -> "SELECT waste wasteType,COUNT(*) recordCount,SUM(kg) effectiveKg FROM latest GROUP BY waste ORDER BY waste";
            case TREND -> TREND.formatted("SELECT id record_id,occurred_at,kg FROM latest");
            case PRODUCER_TREND -> TREND.formatted("SELECT weighing_id record_id,occurred_at,kg "+DETAILS)
                    .replace("COUNT(source.record_id) recordCount", "COUNT(DISTINCT source.record_id) recordCount");
            case PRODUCERS -> PRODUCERS;
            case PRODUCER_DETAILS -> PRODUCER_DETAILS;
            case VEHICLES -> VEHICLES;
            case VEHICLE_DETAILS -> VEHICLE_DETAILS;
        };
        String order = switch (view) {
            case PRODUCERS -> "producerId,servicePointId";
            case PRODUCER_DETAILS -> "occurredAt DESC,weighingId DESC,detailNo";
            case VEHICLES -> "vehicleId,wasteType";
            case VEHICLE_DETAILS -> "occurredAt DESC,weighingId DESC";
            default -> "";
        };
        if (Boolean.TRUE.equals(parameters.get("count"))) {
            sql = "SELECT COUNT(*) rowTotal FROM ("+sql+") relevant";
        } else if (!order.isEmpty()) {
            sql += " ORDER BY "+order+" LIMIT #{f.limit} OFFSET #{f.offset}";
        }
        if (view == View.TREND || view == View.PRODUCER_TREND) scope += BUCKETS;
        return "<script>"+scope+sql.replace(" >= ", " &gt;= ")+ "</script>";
    }
}
