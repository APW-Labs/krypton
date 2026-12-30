package org.apwlabs.krypton.access

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.annotation.RequiresApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.IntentCompat
import org.apwlabs.krypton.Screen
import org.apwlabs.krypton.UnlockScreen
import org.apwlabs.krypton.autofill.Message
import org.apwlabs.krypton.autofill.VaultSessionActivity

class ShareImportActivity : VaultSessionActivity() {
    private var status by mutableStateOf<String?>(null)
    private var working by mutableStateOf(false)

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uris = sharedUris()
        val count = if (uris.size == 1) "1 file" else "${uris.size} files"
        showContent {
            val done = status
            when {
                uris.isEmpty() -> Message("There is no file to add.", "Close") { finish() }
                done != null -> Message(done, "Close") { finish() }
                vm.screen == Screen.Locked -> UnlockScreen(
                    vm = vm, biometric = ::biometric, context = "add $count"
                )

                vm.screen == Screen.Setup -> Message(
                    "Create your vault in Krypton first.", "Close"
                ) { finish() }

                working -> Message("Adding $count…", "Cancel") { finish() }
                else -> Message("Add $count to your vault?", "Add") {
                    working = true
                    import(uris, 0, 0)
                }
            }
        }
    }

    private fun import(uris: List<Uri>, position: Int, failed: Int) {
        if (position >= uris.size) {
            val added = uris.size - failed
            status = if (failed == 0) "Added $added to your vault."
            else "Added $added. Couldn't add $failed."
            return
        }
        val uri = uris[position]
        runCatching {
            val name = vm.documentInfo(uri).first
            vm.importDocument(uri, name, "", "") { error ->
                import(uris, position + 1, if (error == null) failed else failed + 1)
            }
        }.onFailure { import(uris, position + 1, failed + 1) }
    }

    private fun sharedUris(): List<Uri> {
        val found = when (intent.action) {
            Intent.ACTION_SEND -> listOfNotNull(
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            )

            Intent.ACTION_SEND_MULTIPLE -> IntentCompat.getParcelableArrayListExtra(
                intent, Intent.EXTRA_STREAM, Uri::class.java
            ).orEmpty()

            else -> emptyList()
        }
        return found.filter {
            it.scheme == ContentResolver.SCHEME_CONTENT &&
                    it.authority?.startsWith(packageName) != true
        }
    }
}
