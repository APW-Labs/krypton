@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.apwlabs.krypton

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.apwlabs.krypton.crypto.IdRules
import org.apwlabs.krypton.data.DocFiles
import org.apwlabs.krypton.data.IdSecret
import org.apwlabs.krypton.data.IdTemplates
import org.apwlabs.krypton.data.Item
import org.apwlabs.krypton.data.Kind
import org.apwlabs.krypton.scan.ScanDialog
import org.apwlabs.krypton.ui.theme.colors
import java.io.ByteArrayInputStream
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.ceil
import kotlin.math.max
import kotlin.time.Duration.Companion.milliseconds

private class Row3(val label: String, val value: String, val copy: String?)

@Composable
fun IdPage(vm: VaultViewModel, item: Item) {
    val c = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var shown by remember(item.id) { mutableStateOf<IdSecret?>(null) }
    var failed by remember(item.id) { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val seconds = vm.settings[Pref.RevealSeconds]
    val clipSeconds = vm.settings[Pref.ClipboardSeconds]
    val left = remember { Animatable(1f) }
    val secondsLeft by remember { derivedStateOf { ceil(left.value * seconds).toInt() } }
    val context = LocalContext.current
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    var photoNote by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var touched by remember { mutableIntStateOf(0) }
    var pickSide by remember { mutableStateOf<DocFiles.Side?>(null) }
    var scanSide by remember { mutableStateOf<DocFiles.Side?>(null) }
    var offerBack by remember { mutableStateOf(false) }
    val maxSide = remember {
        context.resources.displayMetrics.let {
            max(
                it.widthPixels, it.heightPixels
            ) * 2
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        vm.cancelExpectLeave()
        val side = pickSide
        if (uri != null && side != null) {
            photoNote = null
            vm.attachPhoto(
                id = item.id,
                side = side,
                open = { context.contentResolver.openInputStream(uri) }) { err ->
                photoNote = err
                refresh++
                if (err == null && side == DocFiles.Side.Front && !DocFiles.file(
                        context,
                        item.id,
                        DocFiles.Side.Back
                    ).exists()
                ) offerBack = true
            }
        }
    }
    LaunchedEffect(photo, touched) {
        if (photo != null) {
            delay((vm.settings[Pref.ViewerSeconds] * 1000L).milliseconds); photo = null
        }
    }

    fun viewPhoto(side: DocFiles.Side) = vm.requireAuth(vm.settings.flag(Pref.CardAuthAlways)) {
        scope.launch {
            val b = vm.decodeDocument(item.id, maxSide, side)
            if (b == null) photoNote = "That photo couldn't be shown" else {
                photoNote = null; photo = b
            }
        }
    }

    LaunchedEffect(shown) {
        if (shown != null) {
            left.snapTo(1f); left.animateTo(
                0f, tween(seconds * 1000, easing = LinearEasing)
            ); shown = null
        }
    }

    fun load(use: (IdSecret) -> Unit) = vm.requireAuth(vm.settings.flag(Pref.CardAuthAlways)) {
        try {
            val s = vm.revealId(item.id)
            if (s == null) failed = true else {
                failed = false; use(s)
            }
        } catch (e: Exception) {
            failed = true
        }
    }

    fun copy(label: String, value: String) {
        vm.copySecret(value, clipSeconds)
        snackbar.currentSnackbarData?.dismiss()
        scope.launch { snackbar.showSnackbar("$label copied · clears in $clipSeconds s") }
    }

    val type = shown?.type
    val number = shown?.values?.get("number")
    val (container, content) = Kind.Identity.colors()
    val rows = shown?.let { s ->
        IdTemplates.fields(s.type).filter { it.key != "name" && it.key != "number" }
            .mapNotNull { f -> s.values[f.key]?.let { Row3(f.label, it, it) } }
            .ifEmpty { listOf(Row3("Details", "Nothing else saved", null)) }
    } ?: listOf(Row3("Details", "Reveal to view", null))

    Scaffold(topBar = {
        TopAppBar(title = {}, navigationIcon = {
            IconButton(onClick = { vm.page = Page.Home }) {
                Icon(
                    painterResource(id = R.drawable.ic_back), contentDescription = "Back"
                )
            }
        }, actions = {
            Box {
                IconButton({ menu = true }) {
                    Icon(
                        painterResource(R.drawable.ic_more), "More"
                    )
                }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem({ Text("Delete") }, { menu = false; confirmDelete = true })
                }
            }
        })
    }, snackbarHost = { SnackbarHost(snackbar) }) { inner ->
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
                    Icon(painterResource(R.drawable.ic_id), null, Modifier.size(26.dp), content)
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(item.title, style = MaterialTheme.typography.headlineSmall)
                    Surface(shape = RoundedCornerShape(8.dp), color = c.secondaryContainer) {
                        Text(
                            "IDs",
                            Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            c.onSecondaryContainer,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Surface(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.586f),
                RoundedCornerShape(28.dp),
                container,
                content
            ) {
                Column(Modifier.padding(24.dp), Arrangement.SpaceBetween) {
                    Row(
                        Modifier.fillMaxWidth(),
                        Arrangement.SpaceBetween,
                        Alignment.CenterVertically
                    ) {
                        Text(
                            type?.label ?: item.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1
                        )
                        Icon(painterResource(R.drawable.ic_id), null)
                    }
                    Text(
                        if (type != null && number != null) IdRules.format(
                            type, number
                        ) else "•••• •••• ••••",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 20.sp,
                        maxLines = 1
                    )
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
                        Column(Modifier.weight(1f)) {
                            Text("NAME", style = MaterialTheme.typography.labelSmall)
                            Text(
                                shown?.values?.get("name") ?: "••••••••",
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1
                            )
                        }
                        if (shown == null || shown?.values?.containsKey("dob") == true) Column(
                            horizontalAlignment = Alignment.End
                        ) {
                            Text("BORN", style = MaterialTheme.typography.labelSmall)
                            Text(
                                shown?.values?.get("dob") ?: "••/••/••••",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Block(RoundedCornerShape(28.dp, 28.dp, 4.dp, 4.dp)) {
                    Column(Modifier.padding(24.dp), Arrangement.spacedBy(12.dp)) {
                        if (failed) Text("This item couldn't be decrypted", color = c.error)
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    load { s ->
                                        s.values["number"]?.let {
                                            copy(
                                                "Number", it
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp),
                                shapes = ButtonDefaults.shapes()
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_copy), null, Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp)); Text("Copy number", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = {
                                    if (shown != null) shown = null else load {
                                        shown = it
                                    }
                                },
                                modifier = Modifier.height(56.dp),
                                shapes = ButtonDefaults.shapes()
                            ) {
                                Icon(
                                    painterResource(if (shown == null) R.drawable.ic_eye else R.drawable.ic_eye_off),
                                    null,
                                    Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp)); Text(
                                if (shown == null) "Reveal" else "Hide · ${secondsLeft}s",
                                maxLines = 1
                            )
                            }
                        }
                    }
                }
                rows.forEachIndexed { i, row ->
                    val last = i == rows.lastIndex
                    Block(
                        RoundedCornerShape(
                            4.dp, 4.dp, if (last) 28.dp else 4.dp, if (last) 28.dp else 4.dp
                        )
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 16.dp),
                            Arrangement.spacedBy(16.dp),
                            Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    row.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.onSurfaceVariant
                                )
                                Text(row.value, style = MaterialTheme.typography.bodyLarge)
                            }
                            row.copy?.let { text ->
                                IconButton({
                                    copy(
                                        row.label, text
                                    )
                                }) {
                                    Icon(
                                        painterResource(R.drawable.ic_copy), "Copy ${row.label}"
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = "Photos",
                modifier = Modifier.padding(start = 8.dp, top = 8.dp),
                color = c.primary,
                style = MaterialTheme.typography.titleSmall
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DocFiles.Side.entries.forEachIndexed { i, side ->
                    val exists =
                        remember(refresh) { DocFiles.file(context, item.id, side).exists() }
                    PhotoRow(
                        title = "${side.tag.replaceFirstChar { it.uppercase() }} photo",
                        exists = exists,
                        busy = vm.importing,
                        shape = RoundedCornerShape(
                            topStart = if (i == 0) 28.dp else 4.dp,
                            topEnd = if (i == 0) 28.dp else 4.dp,
                            bottomEnd = if (i == DocFiles.Side.entries.lastIndex) 28.dp else 4.dp,
                            bottomStart = if (i == DocFiles.Side.entries.lastIndex) 28.dp else 4.dp
                        ),
                        onView = { viewPhoto(side) },
                        onPick = {
                            pickSide = side; vm.expectLeave(); picker.launch(arrayOf("image/*"))
                        },
                        onRemove = { vm.removePhoto(item.id, side); refresh++ },
                        onScan = {
                            scanSide = side
                        })
                }
            }
            photoNote?.let { Text(it, Modifier.padding(horizontal = 8.dp), c.error) }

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
    photo?.let { Viewer(it, onTouch = { touched++ }, onClose = { photo = null }) }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete this ID?") },
        text = { Text("It will be permanently removed from this device.") },
        confirmButton = { TextButton({ vm.deleteItem(item.id) }) { Text("Delete") } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancel") } })
    if (offerBack) AlertDialog(
        onDismissRequest = { offerBack = false }, title = { Text("Front saved") },
        text = { Text("Scan the back of this document now?") },
        confirmButton = {
            TextButton({
                offerBack = false; scanSide = DocFiles.Side.Back
            }) { Text("Scan back") }
        },
        dismissButton = { TextButton({ offerBack = false }) { Text("Not now") } })

    scanSide?.let { side ->
        ScanDialog(vm, onClose = { scanSide = null }) { jpeg ->
            scanSide = null
            vm.attachPhoto(
                item.id, side, { ByteArrayInputStream(jpeg) }) { err ->
                jpeg.fill(0)
                photoNote = err
                refresh++
            }
        }
    }
}

@Composable
private fun PhotoRow(
    title: String,
    exists: Boolean,
    busy: Boolean,
    shape: RoundedCornerShape,
    onView: () -> Unit,
    onPick: () -> Unit,
    onRemove: () -> Unit,
    onScan: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    var addMenu by remember { mutableStateOf(false) }

    Block(shape) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(
                    if (exists) "Encrypted on this device" else "Not added",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (exists) {
                TextButton(onClick = onView) { Text("View") }
                Box {
                    IconButton(onClick = { menu = true }) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_more),
                            contentDescription = "More"
                        )
                    }
                    DropdownMenuItem(text = { Text("Scan again") }, onClick = {
                        menu = false
                        onScan()
                    })
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Replace") }, onClick = {
                            menu = false
                            onPick()
                        })
                        DropdownMenuItem(text = { Text("Remove") }, onClick = {
                            menu = false
                            onRemove()
                        })
                    }
                }
            } else Box {
                TextButton(onClick = { addMenu = true }, enabled = !busy) { Text("Add") }
                DropdownMenu(expanded = addMenu, onDismissRequest = { addMenu = false }) {
                    DropdownMenuItem(text = { Text("Scan") }, onClick = {
                        addMenu = false
                        onScan()
                    })
                    DropdownMenuItem(text = { Text("Choose image") }, onClick = {
                        addMenu = false
                        onPick()
                    })
                }
            }
        }
    }
}