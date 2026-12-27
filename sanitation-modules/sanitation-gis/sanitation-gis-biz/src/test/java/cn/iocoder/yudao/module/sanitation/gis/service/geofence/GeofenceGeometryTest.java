package cn.iocoder.yudao.module.sanitation.gis.service.geofence;

import cn.iocoder.yudao.module.sanitation.gis.service.geofence.GeofenceGeometry.Coordinate;
import cn.iocoder.yudao.module.sanitation.gis.service.geofence.GeofenceGeometry.Polygon;
import cn.iocoder.yudao.module.sanitation.gis.service.geofence.GeofenceGeometry.Relation;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GeofenceGeometryTest {
    private static final List<Coordinate> SQUARE = points(
            "100", "20", "100.01", "20", "100.01", "20.01", "100", "20.01");

    @Test
    void exactPointRelationCoversInteriorBoundaryOutsideAndOrientation() {
        Polygon polygon = GeofenceGeometry.polygon(SQUARE);
        assertEquals(Relation.INSIDE, GeofenceGeometry.relation(polygon, point("100.005", "20.005")));
        assertEquals(Relation.OUTSIDE, GeofenceGeometry.relation(polygon, point("100.02", "20.005")));
        assertEquals(Relation.BOUNDARY, GeofenceGeometry.relation(polygon, point("100", "20")));
        assertEquals(Relation.BOUNDARY, GeofenceGeometry.relation(polygon, point("100.005", "20")));
        assertEquals(Relation.BOUNDARY, GeofenceGeometry.relation(polygon, point("100.01", "20.005")));
        assertEquals(Relation.INSIDE, GeofenceGeometry.relation(polygon, point("100.0099999", "20.005")));
        assertEquals(Relation.OUTSIDE, GeofenceGeometry.relation(polygon, point("100.0100001", "20.005")));
        Polygon reversed = GeofenceGeometry.polygon(List.of(SQUARE.get(3), SQUARE.get(2), SQUARE.get(1), SQUARE.get(0)));
        assertEquals(Relation.INSIDE, GeofenceGeometry.relation(reversed, point("100.005", "20.005")));
    }

    @Test
    void concavePolygonAndHalfOpenVertexRayAreExact() {
        Polygon concave = GeofenceGeometry.polygon(points(
                "100", "20", "100.02", "20", "100.02", "20.01",
                "100.01", "20.01", "100.01", "20.02", "100", "20.02"));
        assertEquals(Relation.INSIDE, GeofenceGeometry.relation(concave, point("100.015", "20.005")));
        assertEquals(Relation.OUTSIDE, GeofenceGeometry.relation(concave, point("100.015", "20.015")));
        assertEquals(Relation.BOUNDARY, GeofenceGeometry.relation(concave, point("100.01", "20.01")));
        assertEquals(Relation.OUTSIDE, GeofenceGeometry.relation(SQUARE_POLYGON(), point("100.005", "20.0100001")));
        assertEquals(Relation.INSIDE, GeofenceGeometry.relation(SQUARE_POLYGON(), point("100.005", "20.0099999")));
    }

    @Test
    void permitsCollinearContinuationButRejectsBacktrackingAndCrossings() {
        Polygon collinear = GeofenceGeometry.polygon(points(
                "100", "20", "100.005", "20", "100.01", "20", "100.01", "20.01", "100", "20.01"));
        assertEquals(Relation.INSIDE, GeofenceGeometry.relation(collinear, point("100.007", "20.005")));
        assertThrows(IllegalArgumentException.class, () -> GeofenceGeometry.polygon(points(
                "100", "20", "100.01", "20", "100.005", "20", "100.005", "20.01", "100", "20.01")));
        assertThrows(IllegalArgumentException.class, () -> GeofenceGeometry.polygon(points(
                "100", "20", "100.01", "20.01", "100", "20.01", "100.01", "20")));
        assertThrows(IllegalArgumentException.class, () -> GeofenceGeometry.polygon(points(
                "100", "20", "100.02", "20", "100.02", "20.02", "100.01", "20.02",
                "100.01", "20.01", "100.02", "20.01", "100.02", "20.03")));
    }

    @Test
    void rejectsDuplicateZeroAreaSpanAndUnsupportedLimits() {
        assertThrows(IllegalArgumentException.class, () -> GeofenceGeometry.polygon(points(
                "100", "20", "100.01", "20", "100", "20")));
        assertThrows(IllegalArgumentException.class, () -> GeofenceGeometry.polygon(points(
                "100", "20", "100.01", "20", "100.02", "20")));
        assertThrows(IllegalArgumentException.class, () -> GeofenceGeometry.polygon(points(
                "100", "20", "105.0000001", "20", "105.0000001", "20.01")));
        assertThrows(IllegalArgumentException.class, () -> GeofenceGeometry.polygon(points(
                "100", "85.0000001", "100.01", "85.0000001", "100.01", "85.0000002")));
        assertThrows(IllegalArgumentException.class, () -> GeofenceGeometry.coordinate("0", "0"));
        assertThrows(IllegalArgumentException.class, () -> GeofenceGeometry.coordinate("100.00000001", "20"));
    }

    @Test
    void acceptsTwoHundredDistinctVerticesAndRejectsStoredMutation() {
        List<Coordinate> many = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            double angle = Math.PI * 2 * i / 200;
            String lon = BigDecimal.valueOf(100 + 0.5 * Math.cos(angle))
                    .setScale(7, RoundingMode.HALF_UP).toPlainString();
            String lat = BigDecimal.valueOf(20 + 0.5 * Math.sin(angle))
                    .setScale(7, RoundingMode.HALF_UP).toPlainString();
            many.add(point(lon, lat));
        }
        Polygon polygon = GeofenceGeometry.polygon(many);
        assertEquals(200, polygon.vertexCount());
        assertEquals(Relation.BOUNDARY, GeofenceGeometry.relation(polygon, many.get(0)));
        assertEquals(polygon.canonicalJson(), GeofenceGeometry.decodeStored(
                polygon.canonicalJson(), polygon.vertexCount()).canonicalJson());
        String altered = polygon.canonicalJson().replaceFirst(
                "\\[\"-?[0-9]+\\.[0-9]{7}\"", "[\"100.0000001\"");
        assertThrows(IllegalStateException.class, () -> GeofenceGeometry.decodeStored(
                altered, polygon.vertexCount()));
        assertThrows(IllegalStateException.class, () -> GeofenceGeometry.decodeStored(
                polygon.canonicalJson(), 199));
    }

    private static Polygon SQUARE_POLYGON() {
        return GeofenceGeometry.polygon(SQUARE);
    }

    private static Coordinate point(String longitude, String latitude) {
        return GeofenceGeometry.coordinate(longitude, latitude);
    }

    private static List<Coordinate> points(String... values) {
        List<Coordinate> result = new ArrayList<>();
        for (int i = 0; i < values.length; i += 2) result.add(point(values[i], values[i + 1]));
        return result;
    }
}
