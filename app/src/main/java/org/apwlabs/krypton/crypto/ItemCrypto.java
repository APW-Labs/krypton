package org.apwlabs.krypton.crypto;

import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class ItemCrypto {
    private static final byte VERSION = 1;
    private static final int IV = 12, TAG = 16, WRAPPED = IV + 32 + TAG, HEADER = 1 + WRAPPED;
    private static final SecureRandom RANDOM = new SecureRandom();

    public static byte[] encrypt(byte[] vmk, int kind, long itemId, byte[] plain) throws GeneralSecurityException {
        byte[] dataKey = new byte[32];
        RANDOM.nextBytes(dataKey);
        byte[] kindKey = kindKey(vmk, kind);
        try {
            byte[] aad = aad(kind, itemId);
            byte[] wrapped = seal(kindKey, dataKey, aad);
            byte[] body = seal(dataKey, plain, aad);
            return ByteBuffer.allocate(1 + wrapped.length + body.length).put(VERSION).put(wrapped).put(body).array();
        } finally {
            Arrays.fill(dataKey, (byte) 0);
            Arrays.fill(kindKey, (byte) 0);
        }
    }

    public static byte[] decrypt(byte[] vmk, int kind, long itemId, byte[] blob) throws GeneralSecurityException {
        if (blob.length < HEADER + IV + TAG || blob[0] != VERSION) throw new GeneralSecurityException("Unknown format");
        byte[] aad = aad(kind, itemId);
        byte[] kindKey = kindKey(vmk, kind);
        byte[] dataKey = null;
        try {
            dataKey = open(kindKey, blob, 1, WRAPPED, aad);
            return open(dataKey, blob, HEADER, blob.length - HEADER, aad);
        } finally {
            Arrays.fill(kindKey, (byte) 0);
            if (dataKey != null) Arrays.fill(dataKey, (byte) 0);
        }
    }

    private static byte[] kindKey(byte[] vmk, int kind) throws GeneralSecurityException {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(vmk, "HmacSHA256"));
        return mac.doFinal(("krypton/kind/" + kind).getBytes());
    }

    private static byte[] aad(int kind, long itemId) {
        return ByteBuffer.allocate(13).put(VERSION).putInt(kind).putLong(itemId).array();
    }

    private static byte[] seal(byte[] key, byte[] plain, byte[] aad) throws GeneralSecurityException {
        byte[] iv = new byte[IV];
        RANDOM.nextBytes(iv);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(TAG * 8, iv));
        c.updateAAD(aad);
        byte[] ct = c.doFinal(plain);
        return ByteBuffer.allocate(IV + ct.length).put(iv).put(ct).array();
    }

    private static byte[] open(byte[] key, byte[] blob, int offset, int length, byte[] aad) throws GeneralSecurityException {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(TAG * 8, blob, offset, IV));
        c.updateAAD(aad);
        return c.doFinal(blob, offset + IV, length - IV);
    }
}