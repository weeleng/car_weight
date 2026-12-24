package cn.iocoder.yudao.module.sanitation.gis.dal.mysql;

final class TrackSql {
    private TrackSql() {}

    static final String DIAGNOSTICS = """
        <script>SELECT ranked.vehicle_id,ranked.source_kind,ranked.received_at,ranked.captured_at,ranked.reason_code
        FROM (SELECT vehicle_id,source_kind,received_at,captured_at,reason_code,
                ROW_NUMBER() OVER(PARTITION BY vehicle_id ORDER BY received_at DESC,id DESC) AS row_num
              FROM sanitation_track_inbox WHERE tenant_id=#{tenant} AND project_id=#{project}
                AND outcome=2 AND deleted=0 AND vehicle_id IN
              <foreach collection="vehicles" item="v" open="(" separator="," close=")">#{v}</foreach>) ranked
        WHERE ranked.row_num=1</script>
        """;

    static final String LATEST = """
        <script>SELECT p.* FROM sanitation_vehicle_latest_position l JOIN sanitation_track_point p
          ON p.id=l.point_id AND p.tenant_id=l.tenant_id AND p.project_id=l.project_id AND p.vehicle_id=l.vehicle_id
          AND p.vehicle_history_id=l.vehicle_history_id AND p.source_kind=l.source_kind AND p.deleted=0
        WHERE l.tenant_id=#{tenant} AND l.project_id=#{project} AND l.deleted=0 AND l.vehicle_history_id IN
        <foreach collection="histories" item="h" open="(" separator="," close=")">#{h}</foreach></script>
        """;

    static final String HISTORY = """
        <script>SELECT * FROM sanitation_track_point WHERE tenant_id=#{tenant} AND project_id=#{project}
        AND vehicle_id=#{vehicle} AND deleted=0 AND captured_at &gt;=#{start} AND captured_at &lt;#{end}
        <if test="after != null">AND (captured_at&gt;#{after} OR (captured_at=#{after} AND source_event_id&gt;#{event}))</if>
        ORDER BY captured_at,source_event_id LIMIT #{limit}</script>
        """;

    static final String NEARBY = """
        SELECT * FROM sanitation_track_point WHERE tenant_id=#{tenant} AND project_id=#{project} AND vehicle_id=#{vehicle}
        AND vehicle_history_id=#{history} AND deleted=0 AND captured_at>=#{start} AND captured_at<=#{end}
        ORDER BY captured_at DESC,source_kind,source_event_id DESC LIMIT 1
        """;
}
