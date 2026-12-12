package org.apwlabs.krypton.crypto;

import android.content.Context;
import android.util.AtomicFile;

import java.io.File;
import java.security.GeneralSecurityException;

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


}
