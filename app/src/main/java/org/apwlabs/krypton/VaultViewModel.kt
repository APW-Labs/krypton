package org.apwlabs.krypton

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.PersistableBundle
import android.os.SystemClock
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.apwlabs.krypton.access.Access
import org.apwlabs.krypton.access.Disguise
import org.apwlabs.krypton.autofill.HostMatch
import org.apwlabs.krypton.crypto.QuickUnlock
import org.apwlabs.krypton.crypto.CardRules
import org.apwlabs.krypton.crypto.DocCrypto
import org.apwlabs.krypton.crypto.IdRules
import org.apwlabs.krypton.crypto.ItemCrypto
import org.apwlabs.krypton.crypto.SecureKey
import org.apwlabs.krypton.crypto.UrlGuard
import org.apwlabs.krypton.crypto.VaultKeys
import org.apwlabs.krypton.data.AuditEvent
import org.apwlabs.krypton.data.CardSecret
import org.apwlabs.krypton.data.Credentials
import org.apwlabs.krypton.data.DocFiles
import org.apwlabs.krypton.data.DocSecret
import org.apwlabs.krypton.data.IdSecret
import org.apwlabs.krypton.data.Item
import org.apwlabs.krypton.data.Kind
import org.apwlabs.krypton.data.LinkSecret
import org.apwlabs.krypton.data.LockedJournal
import org.apwlabs.krypton.data.VaultIndex
import org.apwlabs.krypton.share.ShareQueue
import java.io.ByteArrayInputStream
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import kotlin.math.max
import kotlin.time.Duration.Companion.milliseconds

enum class Screen {
    Unlocked, Locked, Setup
}

//enum class Tab {
//    Home, Vault, Security, Settings
//}

sealed interface Page {
    data object Home : Page

    //    data object Settings : Page
    data object About : Page
    data object UnlockStyles : Page
    data object HiddenAccess : Page
    data object SecureSpaces : Page
    data object Activity : Page
    data object Add : Page

    data class Link(val item: Item) : Page
    data class Password(val item: Item) : Page
    data class Card(val item: Item) : Page
    data class Document(val item: Item) : Page
    data class Id(val item: Item) : Page
    data class Category(val kind: Kind) : Page
}

enum class UnlockStyle(val label: String, val summary: String) {
    Standard("Standard", "Master password or fingerprint"),
    Calculator("Calculator", "The app looks and works like a calculator"),
    Picture("Picture password", "Tap 4 points on your own photo")
}

class VaultViewModel(
    app: Application
) : AndroidViewModel(application = app) {
    private val keys = VaultKeys(app)
    private val quick = QuickUnlock(app)
    private var quickVersion by mutableIntStateOf(0)
    val access = Access(app)
    private val prefs = app.getSharedPreferences("throttle", 0)

    private var master: SecureKey? = null
    private var clipJob: Job? = null

    var foreground = true
    var screen by mutableStateOf(if (keys.exists()) Screen.Locked else Screen.Setup); private set
    var busy by mutableStateOf(false); private set
    var message by mutableStateOf<String?>(null)
    var biometricOn by mutableStateOf(Build.VERSION.SDK_INT >= 30 && keys.biometricEnabled()); private set
    val settings = AppSettings(app)
    var page by mutableStateOf<Page>(Page.Home)
    val biometricSupported = Build.VERSION.SDK_INT >= 30

    var index by mutableStateOf<VaultIndex?>(null)
        private set
    var lockAt by mutableLongStateOf(0L)
        private set
    private var idle: Job? = null

    var authAction by mutableStateOf<(() -> Unit)?>(null); private set
    var authFallback by mutableStateOf(false)
    var authError by mutableStateOf<String?>(null); private set
    var verifying by mutableStateOf(false); private set
    var importing by mutableStateOf(false); private set
    private var leaveExpected = false

    private var authedAt = 0L
    private var authFails = 0
    private val journal = LockedJournal(app)

    private var lastLogged = ""
    private var lastLoggedAt = 0L

    var tab by mutableStateOf(Tab.Home)
    var dataVersion by mutableIntStateOf(0)
        private set

    private fun kindKey(kind: Kind): ByteArray? = try {
        master?.derive("krypton/kind/${kind.ordinal}")
    } catch (e: IllegalStateException) {
        null
    }

    private fun <T> withKey(kind: Kind, block: (ByteArray) -> T): T? {
        val key = kindKey(kind) ?: return null
        try {
            return block(key)
        } finally {
            key.fill(0)
        }
    }

    fun log(event: AuditEvent, kind: Kind? = null, itemId: Long = 0) {
        val sig = "${event.code}:${kind?.ordinal}:$itemId"
        val now = SystemClock.elapsedRealtime()
        if (sig == lastLogged && now - lastLoggedAt < 10_000) return
        lastLogged = sig
        lastLoggedAt = now
        runCatching { index?.audit?.append(event, kind?.ordinal ?: -1, itemId) }
    }

    private fun recentlyAuthed(): Boolean {
        val window = settings[Pref.ReauthSeconds]
        return authedAt != 0L && window > 0 && SystemClock.elapsedRealtime() - authedAt < window * 1000L
    }

    fun requireAuth(always: Boolean = false, action: () -> Unit) {
        touch()
        if (!always && recentlyAuthed()) {
            action()
            return
        }
        authError = null
        authFallback = false
        authAction = action
    }

    fun cancelAuth() {
        authAction = null
        authFallback = false
        authError = null
    }

    private fun authSucceeded() {
        authedAt = SystemClock.elapsedRealtime()
        authFails = 0
        val action = authAction
        cancelAuth()
        action?.invoke()
    }

    fun reauthCipher(): Cipher? = try {
        keys.unlockCipher()
    } catch (e: Exception) {
        keys.disableBiometric(); biometricOn = false
        null
    }

    fun onReauthBiometric(cipher: Cipher) {
        try {
            val candidate = keys.finishUnlock(cipher)
            val same = try {
                master?.same(candidate) == true
            } finally {
                candidate.fill(0)
            }
            if (same) authSucceeded() else cancelAuth()
        } catch (e: Exception) {
            cancelAuth()
        }
    }

    fun verifyPassword(pw: ByteArray) {
        if (verifying) {
            pw.fill(0)
            return
        }
        verifying = true
        authError = null
        val current = master
        viewModelScope.launch {
            val ok = try {
                withContext(Dispatchers.Default) {
                    val candidate = keys.unlock(pw)
                    try {
                        current?.same(candidate) == true
                    } finally {
                        candidate.fill(0)
                    }
                }
            } catch (e: Exception) {
                false
            } finally {
                pw.fill(0)
            }
            verifying = false
            if (ok) {
                authSucceeded()
            } else {
                log(AuditEvent.ConfirmFailed)
                if (++authFails >= 5) lock() else authError = "Wrong master password"
            }
        }
    }

    fun touch() {
        idle?.cancel()
        if (master != null) {
            val ms = settings[Pref.AutoLock] * 1000L
            lockAt = SystemClock.elapsedRealtime() + ms
            idle = viewModelScope.launch {
                delay(ms.milliseconds)
                lock()
            }
        }
    }

    fun create(pw: ByteArray): Unit = derive(pw) {
        keys.create(pw)
    }

    fun unlock(pw: ByteArray) {
        val wait = waitMillis()
        if (busy || wait > 0) {
            pw.fill(0)
            if (wait > 0) message = "Try again in ${wait / 1000 + 1} s"
            return
        }
        prefs.edit(commit = true) {
            putInt("fails", prefs.getInt("fails", 0) + 1)
            putLong("since", SystemClock.elapsedRealtime())
        }
        derive(pw) { keys.unlock(pw) }
    }

    fun waitMillis(): Long {
        val extra = prefs.getInt("fails", 0) - 5

        if (extra < 0) return 0
        val now = SystemClock.elapsedRealtime()
        var since = prefs.getLong("since", now)

        if (now < since) {
            since = now
            prefs.edit { putLong("since", now) }
        }

        return ((30_000L shl extra.coerceAtMost(7)) - (now - since)).coerceAtLeast(0)
    }

    fun derive(pw: ByteArray, work: () -> ByteArray): Unit {
        if (busy) {
            pw.fill(0)
            return
        }

        busy = true
        message = null
        viewModelScope.launch {
            try {
                open(withContext(Dispatchers.Default + NonCancellable) { work() })
            } catch (e: AEADBadTagException) {
                journal.record(AuditEvent.UnlockFailed)
                message = "Wrong master password"
            } catch (e: VaultKeys.Damaged) {
                message = "Vault data is damaged or was moved from another device"
            } catch (e: Exception) {
                message = "Couldn't open the vault"
            } finally {
                pw.fill(0)
                busy = false
            }
        }
    }

    private fun open(key: ByteArray): Unit {
        prefs.edit { clear() }
        quick.resetAttempts()

        if (!foreground) {
            key.fill(0)
            screen = Screen.Locked
            return
        }

        val secure = try {
            SecureKey.from(key)
        } finally {
            key.fill(0)
        }
        val opened = try {
            VaultIndex(getApplication<Application>(), secure)
        } catch (e: Exception) {
            secure.close()
            throw e
        }
        runCatching {
            opened.audit.appendAll(journal.read())
            journal.clear()
            opened.audit.append(AuditEvent.Unlocked)
            val days = settings[Pref.AuditDays]
            if (days > 0) opened.audit.prune(System.currentTimeMillis() - days * 86_400_000L)
        }
        index = opened
        master = secure
        runCatching {
            val added = ShareQueue.process(getApplication<Application>()) { saveLink(it.title, "shared", it.url, it.notes) == null }
            if (added > 0) {
                dataVersion++
                Toast.makeText(getApplication<Application>(), if (added == 1) "1 shared link added" else "$added shared links added", Toast.LENGTH_SHORT).show()
            }
        }
        screen = Screen.Unlocked
        authedAt = SystemClock.elapsedRealtime()
        touch()
    }

    fun lock(): Unit {
        if (index != null) log(AuditEvent.Locked)
        idle?.cancel()
        index?.close()
        index = null
        master?.close()
        master = null
        message = null
        page = Page.Home

        if (screen == Screen.Unlocked) {
            screen = Screen.Locked
        }
        tab = Tab.Home
    }

    fun biometricCipher(enroll: Boolean): Cipher? = try {
        if (enroll) {
            keys.enrollCipher()
        } else {
            keys.unlockCipher()
        }
    } catch (e: Exception) {
        keys.disableBiometric(); biometricOn = false
        message = if (enroll) "Biometrics unavailable. Add a fingerprint in Settings."
        else "Biometrics changed. Use your master password."
        null
    }

    fun onBiometric(cipher: Cipher, enroll: Boolean) {
        try {
            if (enroll) {
                val current = master ?: return
                val raw = current.export()
                try {
                    keys.finishEnroll(cipher, raw)
                } finally {
                    raw.fill(0)
                }
                biometricOn = true
                log(AuditEvent.BiometricOn)
            } else open(keys.finishUnlock(cipher))
        } catch (e: Exception) {
            message = "Biometric check failed. Use your master password."
        }
    }

    fun turnOffBiometrics() {
        keys.disableBiometric()
        biometricOn = false
        log(AuditEvent.BiometricOff)
    }

    fun savePassword(title: String, tags: String, entry: Credentials) {
        val plain = entry.pack()
        val host = HostMatch.normalize(entry.website.decodeToString())
        try {
            if (master == null) return
            index?.addWithSecret(Kind.Password, title, tags, host) { id ->
                withKey(Kind.Password) {
                    ItemCrypto.encrypt(it, Kind.Password.ordinal, id, plain)
                } ?: error("The vault is locked")
            }
        } finally {
            plain.fill(0)
            entry.wipe()
        }
    }

    fun copySecret(text: String, seconds: Int, kind: Kind? = null, itemId: Long = 0) {
        log(AuditEvent.ItemCopied, kind, itemId)
        val cm = getApplication<Application>().getSystemService(ClipboardManager::class.java)
        val clip = ClipData.newPlainText("krypton", text)
        clip.description.extras =
            PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
        cm.setPrimaryClip(clip)
        clipJob?.cancel()
        clipJob = viewModelScope.launch {
            delay((seconds * 1000L).milliseconds)
            if (cm.primaryClipDescription?.label == "krypton") {
                if (Build.VERSION.SDK_INT >= 28) cm.clearPrimaryClip()
                else cm.setPrimaryClip(ClipData.newPlainText("", ""))
            }
        }
    }

    fun reveal(id: Long): Credentials? {
        val blob = index?.secret(id) ?: return null
        val plain =
            withKey(Kind.Password) { ItemCrypto.decrypt(it, Kind.Password.ordinal, id, blob) }
                ?: return null
        log(AuditEvent.ItemViewed, Kind.Password, id)
        return try {
            Credentials.unpack(plain)
        } finally {
            plain.fill(0)
        }
    }

    fun deleteItem(id: Long) {
        DocFiles.delete(getApplication(), id)
        index?.delete(id)
        page = Page.Home
        dataVersion++
    }

    fun saveLink(title: String, tags: String, address: String, notes: String): String? {
        val checked = try {
            UrlGuard.check(address)
        } catch (e: IllegalArgumentException) {
            return e.message
        }
        val secret = LinkSecret(checked.url.toByteArray(), notes.toByteArray())
        val plain = secret.pack()
        try {
            if (master == null) return "The vault is locked"
            index?.addWithSecret(Kind.Link, title, tags) { id ->
                withKey(Kind.Link) { ItemCrypto.encrypt(it, Kind.Link.ordinal, id, plain) }
                    ?: error("The vault is locked")
            }
            return null
        } finally {
            plain.fill(0)
            secret.wipe()
        }
    }

    fun revealLink(id: Long): LinkSecret? {
        val blob = index?.secret(id) ?: return null
        val plain = withKey(Kind.Link) { ItemCrypto.decrypt(it, Kind.Link.ordinal, id, blob) }
            ?: return null
        log(AuditEvent.ItemViewed, Kind.Link, id)
        return try {
            LinkSecret.unpack(plain)
        } finally {
            plain.fill(0)
        }
    }

    fun saveCard(
        title: String,
        tags: String,
        holder: String,
        number: String,
        expiry: String,
        cvv: String,
        notes: String
    ): String? {
        val digits = CardRules.normalize(number)
        if (!CardRules.valid(digits)) return "That card number doesn't look right"
        val exp = CardRules.parseExpiry(expiry) ?: return "Enter the expiry as MM/YY"
        val code = if (settings.flag(Pref.StoreCVV)) cvv.trim() else ""
        if (code.isNotEmpty() && !(code.all { it.isDigit() } && code.length == CardRules.brand(
                digits
            ).cvvLength)) return "The security code should be ${CardRules.brand(digits).cvvLength} digits"

        val secret = CardSecret(
            holder = holder.trim().toByteArray(),
            number = digits.toByteArray(),
            expiry = "%02d/%02d".format(exp[0], exp[1] % 100).toByteArray(),
            cvv = code.toByteArray(),
            notes = notes.toByteArray()
        )
        val plain = secret.pack()
        try {
            if (master == null) return "The vault is locked"
            index?.addWithSecret(Kind.Card, title, tags) { id ->
                withKey(Kind.Card) { ItemCrypto.encrypt(it, Kind.Card.ordinal, id, plain) }
                    ?: error("The vault is locked")
            }
            return null
        } finally {
            plain.fill(0)
            secret.wipe()
        }
    }

    fun revealCard(id: Long): CardSecret? {
        val blob = index?.secret(id) ?: return null
        val plain = withKey(Kind.Card) { ItemCrypto.decrypt(it, Kind.Card.ordinal, id, blob) }
            ?: return null
        log(AuditEvent.ItemViewed, Kind.Card, id)
        return try {
            CardSecret.unpack(plain)
        } finally {
            plain.fill(0)
        }
    }

    fun removeSavedCodes(): Int = withKey(Kind.Card) { key ->
        index?.rewriteSecrets(Kind.Card) { id, blob ->
            val plain = ItemCrypto.decrypt(key, Kind.Card.ordinal, id, blob)
            val old = CardSecret.unpack(plain)
            plain.fill(0)
            val packed =
                CardSecret(old.holder, old.number, old.expiry, ByteArray(0), old.notes).pack()
            try {
                ItemCrypto.encrypt(key, Kind.Card.ordinal, id, packed)
            } finally {
                packed.fill(0)
                old.wipe()
            }
        } ?: 0
    } ?: 0

    fun expectLeave() {
        leaveExpected = true
    }

    fun cancelExpectLeave() {
        leaveExpected = false
    }

    fun shouldLockOnLeave(): Boolean {
        val expected = leaveExpected
        leaveExpected = false
        return !expected
    }

    fun documentInfo(uri: Uri): Pair<String, Long> {
        getApplication<Application>().contentResolver.query(
            uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null
        )?.use { c ->
            if (c.moveToFirst()) return (c.getString(0)
                ?: "Document") to (if (c.isNull(1)) -1L else c.getLong(1))
        }
        return "Document" to -1L
    }

    fun importDocument(
        uri: Uri, title: String, tags: String, notes: String, onDone: (String?) -> Unit
    ) {
        val (name, size) = documentInfo(uri)
        if (size > DocFiles.MAX) {
            onDone("Files over 100 MB aren't supported")
            return
        }
        val app = getApplication<Application>()
        importStream(
            name,
            app.contentResolver.getType(uri) ?: "application/octet-stream",
            { app.contentResolver.openInputStream(uri) },
            title,
            tags,
            notes,
            onDone
        )
    }

    fun importScan(
        jpeg: ByteArray, title: String, tags: String, notes: String, onDone: (String?) -> Unit
    ) = importStream(
        "Scan.jpg", "image/jpeg", { ByteArrayInputStream(jpeg) }, title, tags, notes, onDone
    )

    private fun importStream(
        name: String,
        mime: String,
        open: () -> InputStream?,
        title: String,
        tags: String,
        notes: String,
        onDone: (String?) -> Unit
    ) {
        val key = kindKey(Kind.Document) ?: run { onDone("The vault is locked"); return }
        val app = getApplication<Application>()
        importing = true
        viewModelScope.launch {
            val error = withContext(Dispatchers.IO) {
                try {
                    val idx = index ?: return@withContext "The vault is locked"
                    idx.addWithSecret(Kind.Document, title, tags) { id ->
                        try {
                            val bytes = (open() ?: throw IOException("Can't read that file")).use {
                                DocFiles.write(app, key, id, it)
                            }
                            val packed = DocSecret(name, mime, bytes, notes).pack()
                            try {
                                ItemCrypto.encrypt(key, Kind.Document.ordinal, id, packed)
                            } finally {
                                packed.fill(0)
                            }
                        } catch (e: Exception) {
                            DocFiles.delete(app, id)
                            throw e
                        }
                    }
                    null
                } catch (e: Exception) {
                    "Couldn't import that file"
                } finally {
                    key.fill(0)
                }
            }
            importing = false
            onDone(error)
        }
    }

    fun documentDetails(id: Long): DocSecret? {
        val blob = index?.secret(id) ?: return null
        val plain =
            withKey(Kind.Document) { ItemCrypto.decrypt(it, Kind.Document.ordinal, id, blob) }
                ?: return null
        log(AuditEvent.ItemViewed, Kind.Document, id)
        return try {
            DocSecret.unpack(plain)
        } finally {
            plain.fill(0)
        }
    }

    suspend fun decodeDocument(id: Long, maxSide: Int, side: DocFiles.Side? = null): Bitmap? {
        val key = kindKey(DocFiles.kindOf(side)) ?: return null
        val file = DocFiles.file(getApplication(), id, side)
        fun open() = DocCrypto.decrypt(
            key,
            DocFiles.kindOf(side).ordinal,
            DocFiles.bindId(id, side),
            FileInputStream(file).buffered()
        )

        val bitmap = withContext(Dispatchers.IO) {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                open().use { BitmapFactory.decodeStream(it, null, bounds) }
                if (bounds.outWidth <= 0) return@withContext null
                var sample = 1
                while (max(bounds.outWidth, bounds.outHeight) / sample > maxSide) sample *= 2
                val decoded = open().use {
                    BitmapFactory.decodeStream(
                        it, null, BitmapFactory.Options().apply { inSampleSize = sample })
                } ?: return@withContext null
                val degrees = when (open().use {
                    ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)
                }) {
                    6 -> 90f; 3 -> 180f; 8 -> 270f; else -> 0f
                }
                if (degrees == 0f) decoded
                else Bitmap.createBitmap(
                    decoded,
                    0,
                    0,
                    decoded.width,
                    decoded.height,
                    Matrix().apply { postRotate(degrees) },
                    true
                ).also { decoded.recycle() }
            } catch (e: Exception) {
                null
            } finally {
                key.fill(0)
            }
        }
        if (bitmap != null) log(AuditEvent.PhotoViewed, DocFiles.kindOf(side), id)
        return bitmap
    }

    fun saveId(
        title: String, tags: String, type: IdRules.Type, values: Map<String, String>
    ): String? {
        val clean =
            values.mapValues { it.value.trim() }.filterValues { it.isNotEmpty() }.toMutableMap()
        if (clean["name"].isNullOrEmpty()) return "Enter the name on the document"
        val number = clean["number"] ?: return "Enter the document number"
        if (IdRules.blocking(type) && !IdRules.valid(
                type, number
            )
        ) return "That ${type.label.lowercase()} number doesn't look right"
        clean["number"] = IdRules.normalize(number)

        val plain = IdSecret(type, clean).pack()
        try {
            if (master == null) return "The vault is locked"
            index?.addWithSecret(Kind.Identity, title, tags) { id ->
                withKey(Kind.Identity) { ItemCrypto.encrypt(it, Kind.Identity.ordinal, id, plain) }
                    ?: error("The vault is locked")
            }
            return null
        } finally {
            plain.fill(0)
        }
    }

    fun revealId(id: Long): IdSecret? {
        val blob = index?.secret(id) ?: return null
        val plain =
            withKey(Kind.Identity) { ItemCrypto.decrypt(it, Kind.Identity.ordinal, id, blob) }
                ?: return null
        log(AuditEvent.ItemViewed, Kind.Identity, id)
        return try {
            IdSecret.unpack(plain)
        } finally {
            plain.fill(0)
        }
    }

    fun attachPhoto(
        id: Long, side: DocFiles.Side, open: () -> InputStream?, onDone: (String?) -> Unit
    ) {
        val key = kindKey(DocFiles.kindOf(side)) ?: run { onDone("The vault is locked"); return }
        val app = getApplication<Application>()
        importing = true
        viewModelScope.launch {
            val error = withContext(Dispatchers.IO) {
                try {
                    val input = open() ?: throw IOException("Can't read that file")
                    input.use { DocFiles.write(app, key, id, it, side) }
                    null
                } catch (e: Exception) {
                    "Couldn't add that photo"
                } finally {
                    key.fill(0)
                }
            }
            importing = false
            onDone(error)
        }
    }

    fun removePhoto(id: Long, side: DocFiles.Side) {
        DocFiles.file(getApplication(), id, side).delete()
    }

    fun clearActivity(): Int {
        val audit = index?.audit ?: return 0
        val removed = audit.clearAll()
        runCatching { audit.append(AuditEvent.LogCleared) }
        return removed
    }

    fun openTab(target: Tab) {
        tab = target
        page = Page.Home
    }

    fun indexWebsites(): Int {
        val idx = index ?: return 0
        var found = 0
        withKey(Kind.Password) { key ->
            idx.idsOf(Kind.Password).forEach { id ->
                val blob = idx.secret(id) ?: return@forEach
                val plain = ItemCrypto.decrypt(key, Kind.Password.ordinal, id, blob)
                val creds = try {
                    Credentials.unpack(plain)
                } finally {
                    plain.fill(0)
                }
                val host = HostMatch.normalize(creds.website.decodeToString())
                creds.wipe()
                if (host != null) {
                    idx.setHost(id, host); found++
                }
            }
        }
        return found
    }

    fun toggleFavourite(item: Item) {
        index?.setFavourite(item.id, !item.fav)
        dataVersion++
    }

    fun quickEnabled(method: QuickUnlock.Method): Boolean {
        quickVersion
        return quick.enabled(method)
    }

    fun quickImage(): ByteArray? = quick.image()

    fun quickOffsets(): ByteArray? = quick.extra(QuickUnlock.Method.Picture)

    fun removeQuick(method: QuickUnlock.Method) {
        quick.remove(method)
        quickVersion++
    }

    fun enrollQuick(
        method: QuickUnlock.Method,
        secret: ByteArray,
        extra: ByteArray = ByteArray(0),
        image: ByteArray? = null,
        onDone: (Boolean) -> Unit
    ) {
        val raw = master?.export() ?: run { secret.fill(0); onDone(false); return }
        viewModelScope.launch {
            val ok = try {
                withContext(Dispatchers.Default + NonCancellable) {
                    if (image != null) quick.saveImage(image)
                    quick.save(method, secret, raw, extra)
                }
                true
            } catch (e: Exception) {
                false
            } finally {
                raw.fill(0)
                secret.fill(0)
            }
            quickVersion++
            onDone(ok)
        }
    }

    fun quickUnlock(method: QuickUnlock.Method, secret: ByteArray, quiet: Boolean = false) {
        if (busy) {
            secret.fill(0)
            return
        }
        busy = true
        message = null
        viewModelScope.launch {
            try {
                val key = withContext(Dispatchers.Default + NonCancellable) { quick.open(method, secret) }
                if (key != null) {
                    open(key)
                } else if (!quiet) {
                    journal.record(AuditEvent.UnlockFailed)
                    message = if (quick.enabled(method)) "The points didn't match"
                    else "Picture password removed. Use your master password."
                }
            } catch (e: Exception) {
                if (!quiet) message = "Couldn't open the vault"
            } finally {
                secret.fill(0)
                quickVersion++
                busy = false
            }
        }
    }

    val unlockStyle: UnlockStyle
        get() = when {
            access.disguise == Disguise.Calculator -> UnlockStyle.Calculator
            quickEnabled(QuickUnlock.Method.Picture) -> UnlockStyle.Picture
            else -> UnlockStyle.Standard
        }

    fun chooseStandard() {
        removeQuick(QuickUnlock.Method.Code)
        removeQuick(QuickUnlock.Method.Picture)
        if (access.disguise == Disguise.Calculator) access.changeDisguise(Disguise.Krypton)
    }

    fun chooseCalculator(code: String, onDone: (Boolean) -> Unit) =
        enrollQuick(QuickUnlock.Method.Code, code.toByteArray()) { saved ->
            if (saved) {
                removeQuick(QuickUnlock.Method.Picture)
                access.changeDisguise(Disguise.Calculator)
            }
            onDone(saved)
        }

    fun choosePicture(secret: ByteArray, offsets: ByteArray, image: ByteArray, onDone: (Boolean) -> Unit) =
        enrollQuick(QuickUnlock.Method.Picture, secret, offsets, image) { saved ->
            if (saved) {
                removeQuick(QuickUnlock.Method.Code)
                if (access.disguise == Disguise.Calculator) access.changeDisguise(Disguise.Krypton)
            }
            onDone(saved)
        }

    private fun keepOneStyle() {
        if (access.disguise == Disguise.Calculator) quick.remove(QuickUnlock.Method.Picture)
        else quick.remove(QuickUnlock.Method.Code)
    }

    init {
        keepOneStyle()
        access.applyComponents()
    }

    override fun onCleared() = lock()
}