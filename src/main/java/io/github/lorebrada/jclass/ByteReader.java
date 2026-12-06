package io.github.lorebrada.jclass;

/** Big-endian cursor over a byte array. Every read is bounds-checked. */
final class ByteReader {
    private final byte[] data;
    private final int end;
    private int pos;

    ByteReader(byte[] data) {
        this(data, 0, data.length);
    }

    ByteReader(byte[] data, int start, int end) {
        this.data = data;
        this.pos = start;
        this.end = end;
    }

    int position() {
        return pos;
    }

    int remaining() {
        return end - pos;
    }

    private void need(int n) {
        if (n < 0 || n > end - pos) {
            throw new ClassFormatException(
                    "truncated input: need " + n + " bytes at offset " + pos + ", have " + (end - pos));
        }
    }

    int u1() {
        need(1);
        return data[pos++] & 0xFF;
    }

    int s1() {
        need(1);
        return data[pos++];
    }

    int u2() {
        need(2);
        int v = ((data[pos] & 0xFF) << 8) | (data[pos + 1] & 0xFF);
        pos += 2;
        return v;
    }

    int s2() {
        return (short) u2();
    }

    int s4() {
        need(4);
        int v = ((data[pos] & 0xFF) << 24)
                | ((data[pos + 1] & 0xFF) << 16)
                | ((data[pos + 2] & 0xFF) << 8)
                | (data[pos + 3] & 0xFF);
        pos += 4;
        return v;
    }

    /** An unsigned 32-bit length that must fit in an int. */
    int u4Length() {
        int v = s4();
        if (v < 0) {
            throw new ClassFormatException("length " + Integer.toUnsignedString(v) + " is too large");
        }
        return v;
    }

    long s8() {
        long hi = s4() & 0xFFFFFFFFL;
        long lo = s4() & 0xFFFFFFFFL;
        return (hi << 32) | lo;
    }

    byte[] bytes(int n) {
        need(n);
        byte[] out = new byte[n];
        System.arraycopy(data, pos, out, 0, n);
        pos += n;
        return out;
    }

    /**
     * A CONSTANT_Utf8 body: a u2 length followed by "modified UTF-8" (JVMS 4.4.7). It differs from
     * standard UTF-8 in two ways: the null character is encoded in two bytes, and characters outside
     * the Basic Multilingual Plane are encoded as surrogate pairs of three bytes each. Both decode
     * naturally into Java's UTF-16 strings.
     */
    String modifiedUtf8() {
        int len = u2();
        byte[] b = bytes(len);
        StringBuilder sb = new StringBuilder(len);
        int i = 0;
        while (i < len) {
            int c = b[i] & 0xFF;
            if (c >= 0x01 && c <= 0x7F) {
                sb.append((char) c);
                i += 1;
            } else if ((c & 0xE0) == 0xC0 && i + 1 < len && (b[i + 1] & 0xC0) == 0x80) {
                sb.append((char) (((c & 0x1F) << 6) | (b[i + 1] & 0x3F)));
                i += 2;
            } else if ((c & 0xF0) == 0xE0
                    && i + 2 < len
                    && (b[i + 1] & 0xC0) == 0x80
                    && (b[i + 2] & 0xC0) == 0x80) {
                sb.append((char) (((c & 0x0F) << 12) | ((b[i + 1] & 0x3F) << 6) | (b[i + 2] & 0x3F)));
                i += 3;
            } else {
                throw new ClassFormatException("malformed modified UTF-8 at byte " + i);
            }
        }
        return sb.toString();
    }
}
