package org.apwlabs.krypton.crypto;

import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.List;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class AuditChain {
    public static final class Entry {
        public final long seq, time, itemId;
        public final int event, kind;
        public final byte[] mac;

        public Entry(long seq, long time, int event, int kind, long itemId, byte[] mac) {
            this.seq = seq;
            this.time = time;
            this.event = event;
            this.kind = kind;
            this.itemId = itemId;
            this.mac = mac;
        }
    }

    public static byte[] genesis() {
        return new byte[32];
    }

    public static byte[] logKey(byte[] vmk) {
        return hmac(vmk, "krypton/audit/v1".getBytes(), new byte[0]);
    }

    public static byte[] mac(byte[] logKey, byte[] prev, long seq, long time, int event, int kind, long itemId) {
        byte[] body = ByteBuffer.allocate(32).putLong(seq).putLong(time).putInt(event).putInt(kind).putLong(itemId).array();
        return hmac(logKey, prev, body);
    }

    public static int firstBroken(byte[] logKey, byte[] startPrev, long startSeq, List<Entry> entries) {
        byte[] prev = startPrev;
        long expected = startSeq;
        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            if (e.seq != expected) return i;
            byte[] want = mac(logKey, prev, e.seq, e.time, e.event, e.kind, e.itemId);
            if (!MessageDigest.isEqual(want, e.mac)) return i;
            prev = e.mac;
            expected++;
        }
        return -1;
    }

    private static byte[] hmac(byte[] key, byte[] first, byte[] second) {
        try {
            Mac m = Mac.getInstance("HmacSHA256");
            m.init(new SecretKeySpec(key, "HmacSHA256"));
            m.update(first);
            m.update(second);
            return m.doFinal();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}