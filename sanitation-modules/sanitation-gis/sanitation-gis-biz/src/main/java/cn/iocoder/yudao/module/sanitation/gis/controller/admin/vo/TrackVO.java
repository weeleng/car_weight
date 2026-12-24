package cn.iocoder.yudao.module.sanitation.gis.controller.admin.vo;

import java.util.List;

public final class TrackVO {
    private TrackVO() {}

    public record Point(String eventId,String historyId,String capturedAt,String receivedAt,int sourceKind,
                        String longitude,String latitude,String speedKmh,String headingDeg,String accuracyM) {}

    public record Diagnostic(int sourceKind,String capturedAt,String receivedAt,String reason) {}

    public record Vehicle(String vehicleId,String historyId,String plate,String positionState,Point position,
                          Diagnostic diagnostic) {}

    public record Latest(String now,List<Vehicle> list,long total) {}

    public record History(List<Point> list,String nextCursor) {}

    public record WeighingLocation(String status,String reason,String queriedAt,String occurredAt,
                                   String originalLongitude,String originalLatitude,String originalCoordinateSystem,
                                   Point auxiliary,Long deltaMillis) {}
}
