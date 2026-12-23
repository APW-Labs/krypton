package org.apwlabs.krypton.crypto;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PushbackInputStream;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class DocCrypto {
    public static final int CHUNK = 64 * 1024;
    private static final int TAG = 16, MAGIC = 0x4B444F43, FIXED = 18;
    private static final byte VERSION = 1;
    private static final SecureRandom RANDOM = new SecureRandom();

    public static void encrypt(byte[] kindKey, int kind, long itemId, InputStream in, OutputStream out) throws IOException, GeneralSecurityException {
        byte[] fileKey = new byte[32], prefix = new byte[7], plain = new byte[CHUNK];
        RANDOM.nextBytes(fileKey);
        RANDOM.nextBytes(prefix);
        try {
            byte[] blob = ItemCrypto.encrypt(kindKey, kind, itemId, fileKey);
            byte[] header = ByteBuffer.allocate(FIXED + blob.length).putInt(MAGIC).put(VERSION).putInt(CHUNK).put(prefix).putShort((short) blob.length).put(blob).array();
            byte[] aad = aad(header, kind, itemId);
            SecretKeySpec key = new SecretKeySpec(fileKey, "AES");
            PushbackInputStream src = new PushbackInputStream(in, 1);
            out.write(header);
            for (long position = 0; ; position++) {
                int n = readFully(src, plain);
                boolean last = n < CHUNK || atEnd(src);
                out.write(crypt(Cipher.ENCRYPT_MODE, key, prefix, position, last, aad, plain, n));
                if (last) break;
            }
        } finally {
            Arrays.fill(fileKey, (byte) 0);
            Arrays.fill(plain, (byte) 0);
        }
    }

    public static InputStream decrypt(byte[] kindKey, int kind, long itemId, InputStream in) throws IOException, GeneralSecurityException {
        byte[] fixed = readExactly(in, FIXED);
        ByteBuffer b = ByteBuffer.wrap(fixed);
        if (b.getInt() != MAGIC || b.get() != VERSION || b.getInt() != CHUNK)
            throw new GeneralSecurityException("Not a vault document");
        byte[] prefix = new byte[7];
        b.get(prefix);
        int blobLength = b.getShort() & 0xFFFF;
        if (blobLength > 1024) throw new GeneralSecurityException("Not a vault document");
        byte[] blob = readExactly(in, blobLength);
        byte[] header = ByteBuffer.allocate(FIXED + blobLength).put(fixed).put(blob).array();
        byte[] fileKey = ItemCrypto.decrypt(kindKey, kind, itemId, blob);
        return new Plain(new PushbackInputStream(in, 1), fileKey, prefix, aad(header, kind, itemId));
    }

    private static final class Plain extends InputStream {
        private final PushbackInputStream src;
        private final SecretKeySpec key;
        private final byte[] fileKey, prefix, aad, enc = new byte[CHUNK + TAG];
        private byte[] buf = new byte[0];
        private int pos;
        private long position;
        private boolean done;

        Plain(PushbackInputStream src, byte[] fileKey, byte[] prefix, byte[] aad) {
            this.src = src;
            this.fileKey = fileKey;
            this.prefix = prefix;
            this.aad = aad;
            this.key = new SecretKeySpec(fileKey, "AES");
        }

        private boolean fill() throws IOException {
            if (done) return false;
            int n = readFully(src, enc);
            boolean last = n < enc.length || atEnd(src);
            Arrays.fill(buf, (byte) 0);
            try {
                if (n < TAG) throw new AEADBadTagException("Document is cut short");
                buf = crypt(Cipher.DECRYPT_MODE, key, prefix, position++, last, aad, enc, n);
            } catch (GeneralSecurityException e) {
                throw new IOException("Document is damaged", e);
            }
            pos = 0;
            done = last;
            return true;
        }

        @Override
        public int read(byte[] out, int off, int len) throws IOException {
            if (len == 0) return 0;
            while (pos >= buf.length) if (!fill()) return -1;
            int n = Math.min(len, buf.length - pos);
            System.arraycopy(buf, pos, out, off, n);
            pos += n;
            return n;
        }

        @Override
        public int read() throws IOException {
            byte[] one = new byte[1];
            return read(one, 0, 1) < 0 ? -1 : one[0] & 0xFF;
        }

        @Override
        public void close() throws IOException {
            Arrays.fill(buf, (byte) 0);
            Arrays.fill(enc, (byte) 0);
            Arrays.fill(fileKey, (byte) 0);
            src.close();
        }
    }

    private static byte[] crypt(int mode, SecretKeySpec key, byte[] prefix, long position, boolean last, byte[] aad, byte[] data, int length) throws GeneralSecurityException {
        if (position > 0xFFFFFFFFL) throw new GeneralSecurityException("File too large");
        byte[] nonce = ByteBuffer.allocate(12).put(prefix).putInt((int) position).put((byte) (last ? 1 : 0)).array();
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(mode, key, new GCMParameterSpec(TAG * 8, nonce));
        c.updateAAD(aad);
        return c.doFinal(data, 0, length);
    }

    private static byte[] aad(byte[] header, int kind, long itemId) {
        return ByteBuffer.allocate(header.length + 12).put(header).putInt(kind).putLong(itemId).array();
    }

    private static int readFully(InputStream in, byte[] buf) throws IOException {
        int total = 0;
        while (total < buf.length) {
            int n = in.read(buf, total, buf.length - total);
            if (n < 0) break;
            total += n;
        }
        return total;
    }

    private static byte[] readExactly(InputStream in, int length) throws IOException, GeneralSecurityException {
        byte[] out = new byte[length];
        if (readFully(in, out) < length) throw new GeneralSecurityException("Not a vault document");
        return out;
    }

    private static boolean atEnd(PushbackInputStream in) throws IOException {
        int b = in.read();
        if (b < 0) return true;
        in.unread(b);
        return false;
    }
}