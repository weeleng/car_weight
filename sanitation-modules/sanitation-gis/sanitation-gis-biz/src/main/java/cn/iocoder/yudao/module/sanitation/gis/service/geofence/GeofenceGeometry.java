package cn.iocoder.yudao.module.sanitation.gis.service.geofence;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

public final class GeofenceGeometry {
    private GeofenceGeometry() {}

    public enum Relation { INSIDE, OUTSIDE, BOUNDARY }

    public record Coordinate(long longitude7, long latitude7) {
        public String longitudeText() { return text(longitude7); }
        public String latitudeText() { return text(latitude7); }
    }

    public record Polygon(List<Coordinate> closedRing, int vertexCount, String canonicalJson) {
        public Polygon {
            closedRing = List.copyOf(closedRing);
        }
    }

    private static final Pattern DECIMAL = Pattern.compile("-?(?:0|[1-9][0-9]*)(?:\\.[0-9]{1,7})?");
    private static final Pattern CANONICAL_DECIMAL = Pattern.compile("-?(?:0|[1-9][0-9]*)\\.[0-9]{7}");
    private static final long SCALE = 10_000_000L;
    private static final long MAX_LATITUDE_FOR_AREA = 85L * SCALE;
    private static final long MAX_AREA_SPAN = 5L * SCALE;
    private static final ObjectMapper STRICT_JSON = new ObjectMapper(
            JsonFactory.builder().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build())
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    public static Coordinate coordinate(String longitude, String latitude) {
        BigDecimal lon = decimal(longitude);
        BigDecimal lat = decimal(latitude);
        if (lon.compareTo(BigDecimal.valueOf(-180)) < 0 || lon.compareTo(BigDecimal.valueOf(180)) > 0
                || lat.compareTo(BigDecimal.valueOf(-90)) < 0 || lat.compareTo(BigDecimal.valueOf(90)) > 0) {
            throw new IllegalArgumentException("Coordinate outside longitude/latitude bounds");
        }
        long lon7 = lon.setScale(7, RoundingMode.UNNECESSARY).movePointRight(7).longValueExact();
        long lat7 = lat.setScale(7, RoundingMode.UNNECESSARY).movePointRight(7).longValueExact();
        if (lon7 == 0 && lat7 == 0) {
            throw new IllegalArgumentException("Both coordinates cannot be zero");
        }
        return new Coordinate(lon7, lat7);
    }

    public static Polygon polygon(List<Coordinate> vertices) {
        if (vertices == null || vertices.size() < 3 || vertices.size() > 200) {
            throw new IllegalArgumentException("A polygon requires 3 to 200 vertices");
        }
        Set<Coordinate> unique = new HashSet<>();
        long minLon = Long.MAX_VALUE, maxLon = Long.MIN_VALUE;
        long minLat = Long.MAX_VALUE, maxLat = Long.MIN_VALUE;
        List<Coordinate> open = new ArrayList<>(vertices.size());
        for (Coordinate point : vertices) {
            if (point == null || !unique.add(point)) {
                throw new IllegalArgumentException("Polygon vertices must be distinct");
            }
            validateRange(point);
            if (Math.abs(point.latitude7()) > MAX_LATITUDE_FOR_AREA) {
                throw new IllegalArgumentException("Polygon latitude exceeds 85 degrees");
            }
            minLon = Math.min(minLon, point.longitude7());
            maxLon = Math.max(maxLon, point.longitude7());
            minLat = Math.min(minLat, point.latitude7());
            maxLat = Math.max(maxLat, point.latitude7());
            open.add(point);
        }
        if (maxLon - minLon > MAX_AREA_SPAN || maxLat - minLat > MAX_AREA_SPAN) {
            throw new IllegalArgumentException("Polygon span exceeds five degrees");
        }

        List<Coordinate> ring = new ArrayList<>(open.size() + 1);
        ring.addAll(open);
        ring.add(open.get(0));
        int count = open.size();

        BigInteger twiceArea = BigInteger.ZERO;
        for (int i = 0; i < count; i++) {
            Coordinate a = ring.get(i);
            Coordinate b = ring.get(i + 1);
            twiceArea = twiceArea.add(BigInteger.valueOf(a.longitude7())
                            .multiply(BigInteger.valueOf(b.latitude7())))
                    .subtract(BigInteger.valueOf(b.longitude7())
                            .multiply(BigInteger.valueOf(a.latitude7())));
            Coordinate previous = ring.get(i);
            Coordinate current = ring.get(i + 1);
            Coordinate next = ring.get((i + 2) % count);
            BigInteger d1x = BigInteger.valueOf(current.longitude7() - previous.longitude7());
            BigInteger d1y = BigInteger.valueOf(current.latitude7() - previous.latitude7());
            BigInteger d2x = BigInteger.valueOf(next.longitude7() - current.longitude7());
            BigInteger d2y = BigInteger.valueOf(next.latitude7() - current.latitude7());
            if (cross(d1x, d1y, d2x, d2y).signum() == 0
                    && d1x.multiply(d2x).add(d1y.multiply(d2y)).signum() < 0) {
                throw new IllegalArgumentException("Adjacent polygon edges backtrack");
            }
        }
        if (twiceArea.signum() == 0) {
            throw new IllegalArgumentException("Polygon has zero area");
        }

        for (int i = 0; i < count; i++) {
            Coordinate a = ring.get(i), b = ring.get(i + 1);
            for (int j = i + 1; j < count; j++) {
                if (j == i + 1 || (i == 0 && j == count - 1)) continue;
                Coordinate c = ring.get(j), d = ring.get(j + 1);
                if (segmentsIntersect(a, b, c, d)) {
                    throw new IllegalArgumentException("Polygon edges intersect or touch");
                }
            }
        }

        String canonical = encode(ring);
        if (canonical.length() > 16384) {
            throw new IllegalArgumentException("Canonical polygon exceeds 16384 characters");
        }
        return new Polygon(ring, count, canonical);
    }

    public static Polygon decodeStored(String json, int vertexCount) {
        try {
            if (json == null || json.isEmpty() || json.length() > 16384
                    || vertexCount < 3 || vertexCount > 200) throw new IllegalArgumentException();
            JsonNode root = STRICT_JSON.readTree(json);
            if (root == null || !root.isArray() || root.size() != vertexCount + 1) {
                throw new IllegalArgumentException();
            }
            List<Coordinate> open = new ArrayList<>(vertexCount);
            Coordinate first = null;
            Coordinate last = null;
            for (int i = 0; i < root.size(); i++) {
                JsonNode pair = root.get(i);
                if (!pair.isArray() || pair.size() != 2 || !pair.get(0).isTextual()
                        || !pair.get(1).isTextual()) throw new IllegalArgumentException();
                String lonText = pair.get(0).textValue();
                String latText = pair.get(1).textValue();
                if (!CANONICAL_DECIMAL.matcher(lonText).matches()
                        || !CANONICAL_DECIMAL.matcher(latText).matches()) throw new IllegalArgumentException();
                Coordinate point = coordinate(lonText, latText);
                if (!lonText.equals(point.longitudeText()) || !latText.equals(point.latitudeText())) {
                    throw new IllegalArgumentException();
                }
                if (i == 0) first = point;
                last = point;
                if (i < vertexCount) open.add(point);
            }
            if (first == null || !first.equals(last)) throw new IllegalArgumentException();
            Polygon polygon = polygon(open);
            if (!polygon.canonicalJson().equals(json)) throw new IllegalArgumentException();
            return polygon;
        } catch (JsonProcessingException | RuntimeException failure) {
            throw new IllegalStateException("Invalid stored geofence polygon", failure);
        }
    }

    public static Relation relation(Polygon polygon, Coordinate point) {
        if (polygon == null || point == null) throw new IllegalArgumentException("Missing geometry");
        List<Coordinate> ring = polygon.closedRing();
        int count = polygon.vertexCount();
        for (int i = 0; i < count; i++) {
            if (onSegment(point, ring.get(i), ring.get(i + 1))) return Relation.BOUNDARY;
        }
        boolean inside = false;
        for (int i = 0; i < count; i++) {
            Coordinate a = ring.get(i), b = ring.get(i + 1);
            BigInteger ax = BigInteger.valueOf(a.longitude7()), ay = BigInteger.valueOf(a.latitude7());
            BigInteger bx = BigInteger.valueOf(b.longitude7()), by = BigInteger.valueOf(b.latitude7());
            BigInteger px = BigInteger.valueOf(point.longitude7()), py = BigInteger.valueOf(point.latitude7());
            BigInteger cross = bx.subtract(ax).multiply(py.subtract(ay))
                    .subtract(by.subtract(ay).multiply(px.subtract(ax)));
            if (a.latitude7() <= point.latitude7() && point.latitude7() < b.latitude7()) {
                if (cross.signum() > 0) inside = !inside;
            } else if (b.latitude7() <= point.latitude7() && point.latitude7() < a.latitude7()) {
                if (cross.signum() < 0) inside = !inside;
            }
        }
        return inside ? Relation.INSIDE : Relation.OUTSIDE;
    }

    private static void validateRange(Coordinate point) {
        if (point.longitude7() < -180L * SCALE || point.longitude7() > 180L * SCALE
                || point.latitude7() < -90L * SCALE || point.latitude7() > 90L * SCALE
                || point.longitude7() == 0 && point.latitude7() == 0) {
            throw new IllegalArgumentException("Coordinate outside allowed bounds");
        }
    }

    private static BigDecimal decimal(String value) {
        if (value == null || !DECIMAL.matcher(value).matches()) {
            throw new IllegalArgumentException("Invalid coordinate format");
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException failure) {
            throw new IllegalArgumentException("Invalid coordinate format", failure);
        }
    }

    private static String text(long value) {
        return BigDecimal.valueOf(value, 7).toPlainString();
    }

    private static String encode(List<Coordinate> ring) {
        StringBuilder result = new StringBuilder(ring.size() * 28 + 2);
        result.append('[');
        for (int i = 0; i < ring.size(); i++) {
            if (i > 0) result.append(',');
            Coordinate point = ring.get(i);
            result.append("[\"").append(point.longitudeText()).append("\",\"")
                    .append(point.latitudeText()).append("\"]");
        }
        return result.append(']').toString();
    }

    private static BigInteger cross(BigInteger ax, BigInteger ay, BigInteger bx, BigInteger by) {
        return ax.multiply(by).subtract(ay.multiply(bx));
    }

    private static BigInteger orientation(Coordinate a, Coordinate b, Coordinate c) {
        return cross(BigInteger.valueOf(b.longitude7() - a.longitude7()),
                BigInteger.valueOf(b.latitude7() - a.latitude7()),
                BigInteger.valueOf(c.longitude7() - a.longitude7()),
                BigInteger.valueOf(c.latitude7() - a.latitude7()));
    }

    private static boolean onSegment(Coordinate point, Coordinate a, Coordinate b) {
        if (orientation(a, b, point).signum() != 0) return false;
        return point.longitude7() >= Math.min(a.longitude7(), b.longitude7())
                && point.longitude7() <= Math.max(a.longitude7(), b.longitude7())
                && point.latitude7() >= Math.min(a.latitude7(), b.latitude7())
                && point.latitude7() <= Math.max(a.latitude7(), b.latitude7());
    }

    private static boolean segmentsIntersect(Coordinate a, Coordinate b, Coordinate c, Coordinate d) {
        BigInteger o1 = orientation(a, b, c), o2 = orientation(a, b, d);
        BigInteger o3 = orientation(c, d, a), o4 = orientation(c, d, b);
        if (o1.signum() == 0 && onSegment(c, a, b)) return true;
        if (o2.signum() == 0 && onSegment(d, a, b)) return true;
        if (o3.signum() == 0 && onSegment(a, c, d)) return true;
        if (o4.signum() == 0 && onSegment(b, c, d)) return true;
        return opposite(o1, o2) && opposite(o3, o4);
    }

    private static boolean opposite(BigInteger left, BigInteger right) {
        return left.signum() < 0 && right.signum() > 0
                || left.signum() > 0 && right.signum() < 0;
    }
}
