@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.apwlabs.krypton

import android.graphics.Bitmap
import android.text.format.Formatter
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.apwlabs.krypton.data.Item
import org.apwlabs.krypton.data.Kind
import org.apwlabs.krypton.ui.theme.colors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import androidx.compose.ui.platform.LocalLocale

@Composable
fun DocumentPage(vm: VaultViewModel, item: Item) {
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val info = remember(item.id) {
        try {
            vm.documentDetails(item.id)
        } catch (e: Exception) {
            null
        }
    }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var touched by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val maxSide = remember {
        context.resources.displayMetrics.let {
            max(
                it.widthPixels, it.heightPixels
            ) * 2
        }
    }

    LaunchedEffect(bitmap, touched) {
        if (bitmap != null) {
            delay(vm.settings[Pref.ViewerSeconds] * 1000L); bitmap = null
        }
    }

    fun view() = vm.requireAuth(vm.settings.flag(Pref.CardAuthAlways)) {
        scope.launch {
            loading = true; failed = false
            val result = vm.decodeDocument(item.id, maxSide)
            loading = false
            if (result == null) failed = true else bitmap = result
        }
    }

    val (container, content) = Kind.Document.colors()
    Scaffold(topBar = {
        TopAppBar(title = {}, navigationIcon = {
            IconButton({ vm.page = Page.Home }) {
                Icon(
                    painterResource(R.drawable.ic_back), "Back"
                )
            }
        }, actions = {
            Box {
                IconButton({ menu = true }) { Icon(painterResource(R.drawable.ic_more), "More") }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem({ Text("Delete") }, { menu = false; confirmDelete = true })
                }
            }
        })
    }) { inner ->
        Column(
            Modifier
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(16.dp)
        ) {
            Row(
                Modifier.padding(horizontal = 8.dp),
                Arrangement.spacedBy(16.dp),
                Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(56.dp)
                        .background(container, CircleShape), Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_document), null, Modifier.size(26.dp), content
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(item.title, style = MaterialTheme.typography.headlineSmall)
                    Surface(shape = RoundedCornerShape(8.dp), color = c.secondaryContainer) {
                        Text(
                            "Documents",
                            Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            c.onSecondaryContainer,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Block(RoundedCornerShape(28.dp, 28.dp, 4.dp, 4.dp)) {
                    Column(Modifier.padding(24.dp), Arrangement.spacedBy(12.dp)) {
                        Text(
                            "Document",
                            style = MaterialTheme.typography.titleSmall,
                            color = c.primary
                        )
                        Text(
                            if (info == null) "This item couldn't be decrypted" else "Encrypted image",
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (info == null) c.error else c.onSurface
                        )
                        if (failed) Text("This file couldn't be shown", color = c.error)
                        Button(
                            { view() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            enabled = info != null && !loading,
                            shapes = ButtonDefaults.shapes()
                        ) {
                            if (loading) CircularProgressIndicator(
                                Modifier.size(20.dp), strokeWidth = 2.dp
                            )
                            else Icon(
                                painterResource(R.drawable.ic_eye), null, Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp)); Text(if (loading) "Decrypting…" else "View")
                        }
                    }
                }
                Block(RoundedCornerShape(4.dp)) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 16.dp)
                    ) {
                        Text(
                            "File",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.onSurfaceVariant
                        )
                        Text(info?.let {
                            "${it.name} · ${
                                Formatter.formatShortFileSize(
                                    context, it.size
                                )
                            }"
                        } ?: "—", style = MaterialTheme.typography.bodyLarge)
                    }
                }
                Block(RoundedCornerShape(4.dp, 4.dp, 28.dp, 28.dp)) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 16.dp)
                    ) {
                        Text(
                            "Notes",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.onSurfaceVariant
                        )
                        Text(info?.notes?.ifBlank { "No notes" } ?: "—",
                            style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            val fmt = SimpleDateFormat("d MMM yyyy", LocalLocale.current.platformLocale)
            val made = fmt.format(Date(if (item.created > 0) item.created else item.updated))
            Text(
                "Created $made · Updated ${fmt.format(Date(item.updated))}\nEncrypted on this device",
                Modifier.padding(horizontal = 8.dp),
                c.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }

    bitmap?.let { Viewer(it, onTouch = { touched++ }, onClose = { bitmap = null }) }

    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete this document?") },
        text = { Text("The encrypted file will be permanently removed from this device.") },
        confirmButton = { TextButton({ vm.deleteItem(item.id) }) { Text("Delete") } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancel") } })
}

@Composable
internal fun Viewer(bmp: Bitmap, onTouch: () -> Unit, onClose: () -> Unit) {
    DisposableEffect(bmp) { onDispose { bmp.recycle() } }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val state = rememberTransformableState { zoom, pan, _ ->
        scale = (scale * zoom).coerceIn(1f, 6f)
        offset = if (scale == 1f) Offset.Zero else offset + pan
        onTouch()
    }
    Dialog(
        onClose,
        DialogProperties(usePlatformDefaultWidth = false, securePolicy = SecureFlagPolicy.SecureOn)
    ) {
        Surface(Modifier.fillMaxSize(), color = Color.Black) {
            Box {
                Image(
                    bmp.asImageBitmap(), null, Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale; scaleY = scale; translationX = offset.x; translationY =
                            offset.y
                        }
                        .transformable(state)
                        .pointerInput(Unit) {
                            detectTapGestures(onDoubleTap = {
                                scale = 1f; offset = Offset.Zero; onTouch()
                            })
                        }, contentScale = ContentScale.Fit
                )
                IconButton(
                    onClose, Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(8.dp)
                ) {
                    Icon(painterResource(R.drawable.ic_close), "Close", tint = Color.White)
                }
            }
        }
    }
}