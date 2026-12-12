package io.github.lorebrada.jclass;

import java.util.Arrays;

/** A growable big-endian byte buffer, the counterpart of {@link ByteReader}. */
final class ByteWriter {
    private byte[] data = new byte[1024];
    private int size;

    private void ensure(int n) {
        if (size + n > data.length) {
            data = Arrays.copyOf(data, Math.max(data.length * 2, size + n));
        }
    }

    void u1(int v) {
        ensure(1);
        data[size++] = (byte) v;
    }

    void u2(int v) {
        if (v < 0 || v > 0xFFFF) {
            throw new IllegalArgumentException("value " + v + " does not fit in two bytes");
        }
        ensure(2);
        data[size++] = (byte) (v >>> 8);
        data[size++] = (byte) v;
    }

    void s4(int v) {
        ensure(4);
        data[size++] = (byte) (v >>> 24);
        data[size++] = (byte) (v >>> 16);
        data[size++] = (byte) (v >>> 8);
        data[size++] = (byte) v;
    }

    void s8(long v) {
        s4((int) (v >>> 32));
        s4((int) v);
    }

    void bytes(byte[] b) {
        ensure(b.length);
        System.arraycopy(b, 0, data, size, b.length);
        size += b.length;
    }

    /**
     * Modified UTF-8 with its two-byte length (JVMS 4.4.7): the null character takes two bytes, and
     * each half of a surrogate pair is encoded on its own in three.
     */
    void modifiedUtf8(String s) {
        int len = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            len += c >= 0x01 && c <= 0x7F ? 1 : c <= 0x7FF ? 2 : 3;
        }
        if (len > 0xFFFF) {
            throw new IllegalArgumentException("string of " + len + " bytes is too long for the constant pool");
        }
        u2(len);
        ensure(len);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x01 && c <= 0x7F) {
                data[size++] = (byte) c;
            } else if (c <= 0x7FF) {
                data[size++] = (byte) (0xC0 | (c >>> 6));
                data[size++] = (byte) (0x80 | (c & 0x3F));
            } else {
                data[size++] = (byte) (0xE0 | (c >>> 12));
                data[size++] = (byte) (0x80 | ((c >>> 6) & 0x3F));
                data[size++] = (byte) (0x80 | (c & 0x3F));
            }
        }
    }

    int size() {
        return size;
    }

    byte[] toByteArray() {
        return Arrays.copyOf(data, size);
    }
}
