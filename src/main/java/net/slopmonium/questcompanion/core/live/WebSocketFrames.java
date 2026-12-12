package net.slopmonium.questcompanion.core.live;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Encodes server frames and decodes client frames (RFC 6455 §5). */
final class WebSocketFrames {

    static final int OP_CONTINUATION = 0x0;
    static final int OP_TEXT = 0x1;
    static final int OP_BINARY = 0x2;
    static final int OP_CLOSE = 0x8;
    static final int OP_PING = 0x9;
    static final int OP_PONG = 0xA;

    /** We only expect tiny control frames from the page; anything bigger is refused. */
    static final int MAX_CLIENT_PAYLOAD = 4096;

    record Frame(boolean fin, int opcode, byte[] payload) {
    }

    static final class ProtocolException extends IOException {
        private static final long serialVersionUID = 1L;
        final int closeCode;

        ProtocolException(int closeCode, String message) {
            super(message);
            this.closeCode = closeCode;
        }
    }

    private WebSocketFrames() {
    }

    /** Server-to-client frames are never masked. */
    static byte[] encode(int opcode, byte[] payload) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(payload.length + 10);
        out.write(0x80 | opcode);
        int n = payload.length;
        if (n < 126) {
            out.write(n);
        } else if (n <= 0xFFFF) {
            out.write(126);
            out.write(n >>> 8);
            out.write(n);
        } else {
            out.write(127);
            for (int shift = 56; shift >= 0; shift -= 8) out.write((int) ((long) n >>> shift));
        }
        out.writeBytes(payload);
        return out.toByteArray();
    }

    static byte[] text(String text) {
        return encode(OP_TEXT, text.getBytes(StandardCharsets.UTF_8));
    }

    static byte[] close(int code) {
        return encode(OP_CLOSE, new byte[]{(byte) (code >>> 8), (byte) code});
    }

    /** Reads one client frame. Client frames must be masked (§5.1). */
    static Frame read(InputStream stream) throws IOException {
        DataInputStream in = new DataInputStream(stream);
        int b0 = in.readUnsignedByte();
        int b1 = in.readUnsignedByte();
        if ((b0 & 0x70) != 0) throw new ProtocolException(1002, "Reserved bits set");
        if ((b1 & 0x80) == 0) throw new ProtocolException(1002, "Unmasked client frame");
        long length = b1 & 0x7F;
        if (length == 126) length = in.readUnsignedShort();
        else if (length == 127) length = in.readLong();
        if (length < 0 || length > MAX_CLIENT_PAYLOAD) throw new ProtocolException(1009, "Frame too large");
        byte[] mask = in.readNBytes(4);
        byte[] payload = in.readNBytes((int) length);
        if (mask.length < 4 || payload.length < length) throw new IOException("Connection closed mid-frame");
        for (int i = 0; i < payload.length; i++) payload[i] ^= mask[i & 3];
        return new Frame((b0 & 0x80) != 0, b0 & 0x0F, payload);
    }
}
