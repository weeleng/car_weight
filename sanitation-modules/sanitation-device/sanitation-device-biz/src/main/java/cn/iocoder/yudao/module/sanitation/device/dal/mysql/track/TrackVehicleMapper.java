package cn.iocoder.yudao.module.sanitation.device.dal.mysql.track;

import cn.iocoder.yudao.module.sanitation.device.api.TrackVehicleApi.Installation;
import cn.iocoder.yudao.module.sanitation.device.api.TrackVehicleApi.Vehicle;
import cn.iocoder.yudao.module.sanitation.device.api.TrackVehicleApi.HistoryWindow;
import org.apache.ibatis.annotations.*;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface TrackVehicleMapper {
    @Select("""
        SELECT d.id AS device_id,i.id AS installation_id,h.id AS history_id,h.plate_number AS plate,h.waste_type AS waste
        FROM sanitation_device d
        JOIN sanitation_device_installation i ON i.tenant_id=d.tenant_id AND i.device_id=d.id AND i.deleted=0
        JOIN sanitation_vehicle_history h ON h.tenant_id=i.tenant_id AND h.vehicle_id=i.vehicle_id
          AND h.project_id=i.project_id AND h.deleted=0
        WHERE d.tenant_id=#{tenant} AND d.issuer=#{issuer} AND d.device_uid=#{device} AND d.deleted=0
          AND i.project_id=#{project} AND i.vehicle_id=#{vehicle} AND i.terminal_id=#{terminal} AND i.source_grant_id=#{grant}
          AND i.valid_from<=#{at} AND (i.valid_to IS NULL OR i.valid_to>#{at})
          AND h.valid_from<=#{at} AND (h.valid_to IS NULL OR h.valid_to>#{at}) LIMIT 2
        """)
    List<Installation> resolve(@Param("tenant") long tenant, @Param("project") long project,
            @Param("vehicle") long vehicle, @Param("issuer") byte[] issuer, @Param("device") byte[] device,
            @Param("terminal") long terminal, @Param("grant") long grant, @Param("at") LocalDateTime at);

    String CURRENT = """
        FROM sanitation_vehicle_history h JOIN sanitation_vehicle v ON v.tenant_id=h.tenant_id
          AND v.id=h.vehicle_id AND v.status=0 AND v.deleted=0
        WHERE h.tenant_id=#{tenant} AND h.project_id=#{project} AND h.deleted=0
          AND h.valid_from<=#{at} AND (h.valid_to IS NULL OR h.valid_to>#{at})
        """;

    String CURRENT_KITCHEN = CURRENT + " AND h.waste_type='KITCHEN'";

    @Select("SELECT h.vehicle_id,h.id AS history_id,h.plate_number AS plate,h.valid_from " + CURRENT
            + " ORDER BY h.vehicle_id, h.id LIMIT #{limit} OFFSET #{offset}")
    List<Vehicle> current(@Param("tenant") long tenant, @Param("project") long project, @Param("at") LocalDateTime at,
            @Param("limit") int limit, @Param("offset") long offset);

    @Select("SELECT COUNT(*) " + CURRENT)
    long countCurrent(@Param("tenant") long tenant, @Param("project") long project, @Param("at") LocalDateTime at);

    @Select("SELECT h.vehicle_id,h.id AS history_id,h.plate_number AS plate,h.valid_from " + CURRENT_KITCHEN
            + " ORDER BY h.vehicle_id, h.id LIMIT #{limit} OFFSET #{offset}")
    List<Vehicle> currentKitchen(@Param("tenant") long tenant, @Param("project") long project, @Param("at") LocalDateTime at,
                                 @Param("limit") int limit, @Param("offset") long offset);

    @Select("SELECT COUNT(*) " + CURRENT_KITCHEN)
    long countCurrentKitchen(@Param("tenant") long tenant, @Param("project") long project, @Param("at") LocalDateTime at);

    @Select("SELECT h.vehicle_id,h.id AS history_id,h.plate_number AS plate,h.valid_from " + CURRENT
            + " AND h.vehicle_id=#{vehicle} ORDER BY h.id LIMIT 2")
    List<Vehicle> currentById(@Param("tenant") long tenant, @Param("project") long project,
                              @Param("at") LocalDateTime at, @Param("vehicle") long vehicle);

    @Select("""
        SELECT EXISTS(SELECT 1 FROM sanitation_vehicle_history h WHERE h.tenant_id=#{tenant} AND h.project_id=#{project}
         AND h.vehicle_id=#{vehicle} AND h.deleted=0 AND h.valid_from<#{end}
         AND (h.valid_to IS NULL OR h.valid_to>#{start}))
        """)
    boolean hasHistory(@Param("tenant") long tenant,@Param("project") long project,@Param("vehicle") long vehicle,
            @Param("start") LocalDateTime start,@Param("end") LocalDateTime end);

    @Select("""
        SELECT h.id AS historyId, h.valid_from AS validFrom, h.valid_to AS validTo
          FROM sanitation_vehicle_history h
         WHERE h.tenant_id = #{tenant} AND h.project_id = #{project}
           AND h.vehicle_id = #{vehicle} AND h.deleted = 0
           AND h.valid_from < #{to} AND (h.valid_to IS NULL OR h.valid_to > #{from})
         ORDER BY h.valid_from, h.id LIMIT #{limit}
        """)
    List<HistoryWindow> historyWindows(@Param("tenant") long tenant, @Param("project") long project,
                                       @Param("vehicle") long vehicle,
                                       @Param("from") LocalDateTime from, @Param("to") LocalDateTime to,
                                       @Param("limit") int limit);
}
