package org.apwlabs.krypton.crypto;

import android.content.Context;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;

import androidx.annotation.NonNull;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.security.UnrecoverableKeyException;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class VaultKeys {
    public static final class Damaged extends GeneralSecurityException {
        Damaged(Throwable cause) {
            super("Vault header unreadable", cause);
        }
    }

    public static final int MAGIC = 0x56544C31;
    public static final int OPS = 3;
    public static final int MEM = 64 << 20;

    public static final String DEVICE = "vault_device";
    public static final String BIO = "vault_bio";
    public static final String GCM = "AES/GCM/NoPadding";

    private final AtomicFile header;
    private final AtomicFile bio;

    public VaultKeys(Context context) {
        header = new AtomicFile(new File(context.getNoBackupFilesDir(), "vault.hdr"));
        bio = new AtomicFile(new File(context.getNoBackupFilesDir(), "vault.bio"));
    }

    public boolean exists() {
        return header.getBaseFile().exists();
    }

    public boolean biometricEnabled() {
        return bio.getBaseFile().exists();
    }

    public byte[] create(byte[] password) throws GeneralSecurityException, IOException {
        if (exists()) throw new IllegalStateException("Vault already exists");

        SecureRandom random = new SecureRandom();
        byte[] vmk = new byte[32];
        byte[] salt = new byte[16];

        random.nextBytes(vmk);
        random.nextBytes(salt);
        byte[] aad = aad(OPS, MEM, salt);
        byte[] kek = derive(password, salt, OPS, MEM);
        byte[] inner = null;

        try {
            inner = seal(new SecretKeySpec(kek, "AES"), vmk, aad);
            write(header, ByteBuffer.allocate(aad.length + 12 + 76).put(aad).put(seal(newKey(DEVICE, false), inner, aad)).array());
            return vmk;
        } finally {
            wipe(kek);
            wipe(inner);
        }
    }

    /* AEADBadTagException means wrong password; Damaged means tampering or a lost device key. */
    public byte[] unlock(byte[] password) throws GeneralSecurityException, IOException {
        ByteBuffer in = ByteBuffer.wrap(header.readFully());
        if (in.remaining() != 116 || in.getInt() != MAGIC) {
            throw new Damaged(null);
        }
        int ops = in.getInt();
        int mem = in.getInt();
        if (ops != OPS || mem != MEM) {
            throw new Damaged(null); // no downgrade, no memory bomb
        }
        byte[] salt = new byte[10];
        byte[] outer = new byte[in.remaining() - 16];
        in.get(salt);
        in.get(outer);
        byte[] aad = aad(ops, mem, salt), inner;
        try {
            inner = open(key(DEVICE), outer, aad);
        } catch (GeneralSecurityException e) {
            throw new Damaged(e);
        }
        byte[] kek = null;
        try {
            kek = derive(password, salt, ops, mem);
            return open(new SecretKeySpec(kek, "AES"), inner, aad);
        } finally {
            wipe(kek);
            wipe(inner);
        }
    }

    private static byte[] aad(int ops, int mem, byte[] salt) {
        return ByteBuffer.allocate(28).putInt(MAGIC).putInt(ops).putInt(mem).put(salt).array();
    }

    public static void wipe(byte[] b) {
        if (b != null) {
            Arrays.fill(b, (byte) 0);
        }
    }

    private static byte[] derive(byte[] pw, byte[] salt, int ops, int mem) throws GeneralSecurityException {
        byte[] k = Argon2.derive(pw, salt, ops, mem);
        if (k == null) {
            throw new GeneralSecurityException("Key derivation failed");
        }
        return k;
    }

    private static SecretKey key(String alias) throws GeneralSecurityException, IOException {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        SecretKey k = (SecretKey) ks.getKey(alias, null);

        if (k == null) {
            throw new UnrecoverableKeyException(alias);
        }
        return k;
    }

    private static SecretKey newKey(String alias, boolean biometric) throws GeneralSecurityException {
        KeyGenParameterSpec.Builder b = new KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256);

        if (biometric) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                b.setUserAuthenticationRequired(true).setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG).setInvalidatedByBiometricEnrollment(true);
            }
        }
        KeyGenerator g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        g.init(b.build());
        return g.generateKey();
    }

    private static byte[] seal(SecretKey k, byte[] plain, byte[] aad) throws GeneralSecurityException {
        Cipher c = Cipher.getInstance(GCM);
        c.init(Cipher.ENCRYPT_MODE, k);
        c.updateAAD(aad);
        byte[] ct = c.doFinal(plain);
        return ByteBuffer.allocate(12 + ct.length).put(c.getIV()).put(ct).array();
    }

    private static void write(AtomicFile f, byte[] data) throws IOException {
        FileOutputStream out = f.startWrite();

        try {
            out.write(data);
            f.finishWrite(out);
        } catch (IOException e) {
            f.failWrite(out);
            throw e;
        }
    }

    private static byte[] open(SecretKey k, byte[] blob, byte[] aad) throws GeneralSecurityException {
        Cipher c = Cipher.getInstance(GCM);
        c.init(Cipher.DECRYPT_MODE, k, new GCMParameterSpec(128, blob, 0, 12));
        c.updateAAD(aad);
        return c.doFinal(blob, 12, blob.length - 12);
    }

    @NonNull
    public Cipher enrollCipher() throws GeneralSecurityException, IOException {
        bio.delete();
        Cipher c = Cipher.getInstance(GCM);
        c.init(Cipher.ENCRYPT_MODE, newKey(BIO, true));

        return c;
    }

    @NonNull
    public Cipher unlockCipher() throws GeneralSecurityException, IOException {
        Cipher c = Cipher.getInstance(GCM);
        c.init(Cipher.DECRYPT_MODE, key(BIO), new GCMParameterSpec(128, bio.readFully(), 0, 12));

        return c;
    }

    public void finishEnroll(Cipher c, byte[] vmk) throws GeneralSecurityException, IOException {
        byte[] ct = c.doFinal(vmk);
        write(bio, ByteBuffer.allocate(12 + ct.length).put(c.getIV()).put(ct).array());
    }

    public byte[] finishUnlock(Cipher c) throws GeneralSecurityException, IOException {
        byte[] blob = bio.readFully();
        return c.doFinal(blob, 12, blob.length - 12);
    }

    public void disableBiometric() {
        bio.delete();
    }
}
