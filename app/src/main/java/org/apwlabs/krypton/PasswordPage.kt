@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package org.apwlabs.krypton

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import org.apwlabs.krypton.data.Credentials
import org.apwlabs.krypton.data.Item
import org.apwlabs.krypton.data.Kind
import org.apwlabs.krypton.ui.theme.KryptonTheme

@Composable
fun PasswordPage(vm: VaultViewModel, item: Item) {
    PasswordPage(
        item = item,
        revealSeconds = vm.settings[Pref.RevealSeconds],
        onBackClick = { vm.page = Page.Home },
        onTouch = { vm.touch() },
        onReveal = { id -> vm.reveal(id) }
    )
}

@Composable
fun PasswordPage(
    item: Item,
    revealSeconds: Int,
    onBackClick: () -> Unit,
    onTouch: () -> Unit,
    onReveal: (Long) -> Credentials?
) {
    var shown by remember { mutableStateOf<Pair<String, String>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val left = remember { Animatable(1f) }

    LaunchedEffect(shown) {
        if (shown != null) {
            left.snapTo(1f); left.animateTo(
                0f, tween(revealSeconds * 1000, easing = LinearEasing)
            ); shown = null
        }
    }
    val c = MaterialTheme.colorScheme

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(item.title) }, navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(
                        painterResource(id = R.drawable.ic_back), contentDescription = "Back"
                    )
                }
            })
        }) { inner ->
        Column(
            Modifier
                .padding(paddingValues = inner)
                .verticalScroll(state = rememberScrollState())
                .padding(all = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp), color = c.surfaceContainerHigh
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("Password", style = MaterialTheme.typography.titleSmall, color = c.primary)
                    PasswordTiles(shown?.second)
                    shown?.let { (_, pw) ->
                        val bits = strengthBits(pw)
                        LinearWavyProgressIndicator(
                            { (bits / 128).toFloat().coerceIn(0f, 1f) }, Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "${strengthLabel(bits)} · ${bits.toInt()} bits",
                            color = c.onSurfaceVariant
                        )
                    }
                }
            }
            Group { Entry(title = "Username", summary = shown?.first ?: "••••••••") }
            error?.let { Text(text = it, color = c.error) }
            Button(
                onClick = {
                    onTouch()
                    if (shown != null) shown = null
                    else try {
                        val entry = onReveal(item.id)
                        if (entry == null) error = "No password stored for this item"
                        else {
                            error = null; shown =
                                entry.user.decodeToString() to entry.password.decodeToString(); entry.wipe()
                        }
                    } catch (e: Exception) {
                        error = "This item couldn't be decrypted"
                    }
                }, modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                if (shown != null) {
                    CircularProgressIndicator(
                        progress = { left.value },
                        Modifier.size(20.dp),
                        color = LocalContentColor.current,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Text(if (shown == null) "Reveal" else "Hide")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PasswordPagePreview() {
    KryptonTheme {
        PasswordPage(
            item = Item(
                id = 1L,
                kind = Kind.Password,
                title = "Example Password",
                tags = "sample"
            ),
            revealSeconds = 20,
            onBackClick = {},
            onTouch = {},
            onReveal = {
                Credentials(
                    user = "user@example.com".toByteArray(),
                    password = "P@ssw0rd123!".toByteArray()
                )
            }
        )
    }
}