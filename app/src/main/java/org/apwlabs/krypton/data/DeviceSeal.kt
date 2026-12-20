package org.apwlabs.krypton.data

import android.content.Context
import android.util.AtomicFile
import android.util.Base64
import java.io.File
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object DeviceSeal {
    private const val ALIAS = "vault_device"

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        return store.getKey(ALIAS, null) as? SecretKey
            ?: throw GeneralSecurityException("No device key")
    }

    fun seal(plain: ByteArray, aad: ByteArray): ByteArray {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key())
        c.updateAAD(aad)
        return c.iv + c.doFinal(plain)
    }

    fun open(blob: ByteArray, aad: ByteArray): ByteArray {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, blob, 0, 12))
        c.updateAAD(aad)
        return c.doFinal(blob, 12, blob.size - 12)
    }
}

object AuditAnchor {
    private val aad = "krypton/anchor/v1".toByteArray()
    private fun file(c: Context) = AtomicFile(File(c.noBackupFilesDir, "audit.anchor"))

    fun save(c: Context, seq: Long, mac: ByteArray) {
        runCatching {
            val f = file(c)
            val out = f.startWrite()
            try {
                out.write(
                    DeviceSeal.seal(
                        ByteBuffer.allocate(8 + mac.size).putLong(seq).put(mac).array(), aad
                    )
                )
                f.finishWrite(out)
            } catch (e: Exception) {
                f.failWrite(out); throw e
            }
        }
    }

    fun load(c: Context): Pair<Long, ByteArray>? {
        val f = file(c)
        if (!f.baseFile.exists()) return null
        return runCatching {
            val b = ByteBuffer.wrap(DeviceSeal.open(f.readFully(), aad))
            b.long to ByteArray(b.remaining()).also { b.get(it) }
        }.getOrNull()
    }
}

class LockedJournal(context: Context) {
    private val file = File(context.noBackupFilesDir, "audit.journal")
    private val aad = "krypton/journal/v1".toByteArray()

    @Synchronized
    fun record(event: AuditEvent, time: Long = System.currentTimeMillis()) {
        runCatching {
            if (file.exists() && file.length() > MAX_BYTES) return
            val plain = ByteBuffer.allocate(12).putLong(time).putInt(event.code).array()
            file.appendText(
                Base64.encodeToString(
                    DeviceSeal.seal(plain, aad), Base64.NO_WRAP
                ) + "\n"
            )
        }
    }

    @Synchronized
    fun read(): List<Pair<Long, AuditEvent>> {
        if (!file.exists()) return emptyList()
        return file.readLines().mapNotNull { line ->
            runCatching {
                val b = ByteBuffer.wrap(DeviceSeal.open(Base64.decode(line, Base64.NO_WRAP), aad))
                val time = b.long
                AuditEvent.fromCode(b.int)?.let { time to it }
            }.getOrNull()
        }
    }

    @Synchronized
    fun clear() {
        file.delete()
    }

    private companion object {
        const val MAX_BYTES = 40_000L
    }
}