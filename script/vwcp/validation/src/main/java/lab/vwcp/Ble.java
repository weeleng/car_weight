package lab.vwcp;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class Ble {
    private static final int HEADER = 12;
    private record Key(String connection, String session, long id) {}
    private static final class Group {
        final long started;
        final byte[] frame;
        final BitSet seen;
        final int capacity;

        Group(long started, int total, int count, int capacity) {
            this.started = started;
            frame = new byte[total];
            seen = new BitSet(count);
            this.capacity = capacity;
        }
    }

    private final Map<Key, Group> groups = new HashMap<>();
    int peak;

    static List<byte[]> split(byte[] frame, int mtu, long id) {
        int capacity = mtu - 3 - HEADER;
        Wire.require(capacity > 0 && frame.length >= Wire.OVERHEAD && frame.length <= Wire.MAX
                && id >= 0 && id <= 0xffffffffL, "FRAGMENT_SIZE");
        List<byte[]> packets = new ArrayList<>();
        int count = (frame.length + capacity - 1) / capacity;
        for (int i = 0, offset = 0; offset < frame.length; i++, offset += capacity) {
            int size = Math.min(capacity, frame.length - offset);
            ByteBuffer packet = Wire.le(new byte[HEADER + size]);
            packet.putInt((int) id).putShort((short) i).putShort((short) count)
                    .putShort((short) frame.length).putShort((short) offset).put(frame, offset, size);
            packets.add(packet.array());
        }
        return packets;
    }

    void expire(long now) {
        groups.values().removeIf(group -> now - group.started >= 3000);
    }

    void disconnect(String connection) {
        groups.keySet().removeIf(key -> key.connection.equals(connection));
    }

    int active() { return groups.size(); }

    Wire.Frame accept(String connection, String link, int mtu, long now, byte[] bytes, Wire.Session session) {
        expire(now);
        int capacity = mtu - 3 - HEADER;
        Wire.require(capacity > 0 && bytes.length > HEADER && bytes.length <= mtu - 3, "FRAGMENT_SIZE");
        ByteBuffer packet = Wire.le(bytes);
        Key key = new Key(connection, link, Integer.toUnsignedLong(packet.getInt()));
        int index = Short.toUnsignedInt(packet.getShort()), count = Short.toUnsignedInt(packet.getShort());
        int total = Short.toUnsignedInt(packet.getShort()), offset = Short.toUnsignedInt(packet.getShort());
        try {
            Wire.require(total >= Wire.OVERHEAD && total <= Wire.MAX && count == (total + capacity - 1) / capacity
                    && index < count && offset == index * capacity
                    && packet.remaining() == Math.min(capacity, total - offset), "FRAGMENT_RANGE");
            Group group = groups.get(key);
            if (group == null) {
                long sameLink = groups.keySet().stream().filter(candidate ->
                        candidate.connection.equals(connection) && candidate.session.equals(link)).count();
                Wire.require(groups.size() < 4 && sameLink < 2, "FRAGMENT_LIMIT");
                group = new Group(now, total, count, capacity);
                groups.put(key, group);
                peak = Math.max(peak, groups.values().stream().mapToInt(item -> item.frame.length).sum());
            }
            Wire.require(group.frame.length == total && group.capacity == capacity, "FRAGMENT_COLLISION");
            if (group.seen.get(index)) {
                Wire.require(Arrays.equals(bytes, HEADER, bytes.length, group.frame, offset,
                        offset + packet.remaining()), "FRAGMENT_COLLISION");
                return null;
            }
            packet.get(group.frame, offset, packet.remaining());
            group.seen.set(index);
            if (group.seen.cardinality() < count) return null;
            groups.remove(key);
            return Wire.decode(group.frame, session);
        } catch (IllegalArgumentException failure) {
            groups.remove(key);
            throw failure;
        }
    }
}
