package lab.vwcp;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.HexFormat;

/** Binary stdin exchange for cross-language tests. No keys on argv. */
public final class Reference {
    private Reference() {}

    public static void main(String[] args) throws Exception {
        if (args.length != 2) System.exit(2);
        try {
            int keyed = System.in.read();
            if (keyed < 0 || keyed > 1) System.exit(2);
            byte[] key = System.in.readNBytes(keyed * 32);
            byte[] data = System.in.readNBytes(Wire.MAX + 1);
            Wire.require(data.length >= Wire.HEAD && data.length <= Wire.MAX, "INPUT_LENGTH");
            ByteBuffer b = Wire.le(data);
            byte[] board = Arrays.copyOfRange(data, 12, 28), nonce = Arrays.copyOfRange(data, 56, 72);
            int direction = Integer.parseInt(args[1]);
            // Profile pins the authorized nonce and negotiated key version independently of the wire.
            byte[] expectedNonce = new byte[16];
            expectedNonce[0] = 2;
            Wire.Session session = keyed == 0 ? null : new Wire.Session(key, direction, 7, expectedNonce);
            switch (args[0]) {
                case "encode" -> {
                    byte[] frame = Wire.encode(new Wire.Frame(data[4] & 255, data[5] & 255,
                            Integer.toUnsignedLong(b.getInt(8)), board, b.getLong(28), b.getLong(36),
                            b.getLong(44), Short.toUnsignedInt(b.getShort(54)), nonce,
                            Arrays.copyOfRange(data, 72, data.length)), session);
                    System.out.write(frame);
                    System.out.flush();
                }
                case "decode" -> {
                    Wire.Frame frame = Wire.decode(data, session);
                    System.out.printf("%d %d %d %d %d %08x %s %016x %016x %016x %d %d %04x%n",
                            data[2], data[3], frame.type(), frame.flags(), data.length, frame.transport(),
                            HexFormat.of().formatHex(frame.board()), frame.epoch(), frame.seq(), frame.time(),
                            frame.payload().length, frame.version(), Short.toUnsignedInt(b.getShort(data.length - 34)));
                }
                default -> System.exit(2);
            }
        } catch (IllegalArgumentException failure) {
            System.exit(1);
        }
    }
}
