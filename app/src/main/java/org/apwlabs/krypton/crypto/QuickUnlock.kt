package org.apwlabs.krypton.crypto

import android.content.Context
import android.util.AtomicFile
import androidx.core.content.edit
import org.apwlabs.krypton.data.DeviceSeal
import java.io.File
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

class QuickUnlock(private val context: Context) {
    enum class Method(val file: String, val limit: Int) {
        Code("quick.code", 10), Picture("quick.picture", 5)
    }

    private val prefs = context.getSharedPreferences("quick", 0)

    private fun atomic(name: String) = AtomicFile(File(context.noBackupFilesDir, name))

    private fun aad(method: Method) = "krypton/quick/${method.name}".toByteArray()

    fun enabled(method: Method) = atomic(method.file).baseFile.exists()

    fun save(method: Method, secret: ByteArray, vmk: ByteArray, extra: ByteArray = ByteArray(0)) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val kek = derive(secret, salt)
        try {
            val cipher = Cipher.getInstance(VaultKeys.GCM)
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(kek, "AES"))
            cipher.updateAAD(aad(method))
            val sealed = cipher.doFinal(vmk)
            val plain = ByteBuffer.allocate(4 + extra.size + 16 + 12 + sealed.size)
                .putInt(extra.size).put(extra).put(salt).put(cipher.iv).put(sealed).array()
            write(method.file, DeviceSeal.seal(plain, aad(method)))
            prefs.edit(commit = true) { remove(method.name) }
        } finally {
            kek.fill(0)
        }
    }

    fun resetAttempts() = prefs.edit(commit = true) { clear() }

    fun extra(method: Method): ByteArray? = runCatching {
        val b = read(method)
        ByteArray(b.int).also { b.get(it) }
    }.getOrNull()

    fun open(method: Method, secret: ByteArray): ByteArray? {
        if (!enabled(method)) return null
        val attempt = prefs.getInt(method.name, 0) + 1
        prefs.edit(commit = true) { putInt(method.name, attempt) }
        val b = read(method)
        b.position(4 + b.getInt(0))
        val salt = ByteArray(16).also { b.get(it) }
        val iv = ByteArray(12).also { b.get(it) }
        val sealed = ByteArray(b.remaining()).also { b.get(it) }
        val kek = derive(secret, salt)
        return try {
            val cipher = Cipher.getInstance(VaultKeys.GCM)
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(kek, "AES"), GCMParameterSpec(128, iv))
            cipher.updateAAD(aad(method))
            cipher.doFinal(sealed).also { prefs.edit(commit = true) { remove(method.name) } }
        } catch (e: AEADBadTagException) {
            if (attempt >= method.limit) remove(method)
            null
        } finally {
            kek.fill(0)
        }
    }

    fun remove(method: Method) {
        atomic(method.file).delete()
        if (method == Method.Picture) atomic(IMAGE).delete()
        prefs.edit(commit = true) { remove(method.name) }
    }

    fun saveImage(jpeg: ByteArray) = write(IMAGE, DeviceSeal.seal(jpeg, IMAGE.toByteArray()))

    fun image(): ByteArray? =
        runCatching { DeviceSeal.open(atomic(IMAGE).readFully(), IMAGE.toByteArray()) }.getOrNull()

    private fun read(method: Method) =
        ByteBuffer.wrap(DeviceSeal.open(atomic(method.file).readFully(), aad(method)))

    private fun derive(secret: ByteArray, salt: ByteArray): ByteArray =
        Argon2.derive(secret, salt, VaultKeys.OPS, VaultKeys.MEM) ?: error("Key derivation failed")

    private fun write(name: String, data: ByteArray) {
        val file = atomic(name)
        val out = file.startWrite()
        try {
            out.write(data)
            file.finishWrite(out)
        } catch (e: Exception) {
            file.failWrite(out)
            throw e
        }
    }

    private companion object {
        const val IMAGE = "quick.image"
    }
}
