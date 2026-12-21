@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)

package org.apwlabs.krypton

import android.net.Uri
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.apwlabs.krypton.crypto.CardRules
import org.apwlabs.krypton.crypto.IdRules
import org.apwlabs.krypton.crypto.PasswordGenerator
import org.apwlabs.krypton.data.Credentials
import org.apwlabs.krypton.data.FieldKind
import org.apwlabs.krypton.data.IdTemplates
import org.apwlabs.krypton.data.Kind
import org.apwlabs.krypton.scan.ScanDialog
import org.apwlabs.krypton.ui.theme.colors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.apwlabs.krypton.crypto.IdRules.Type as IdType

internal val Kind.icon
    get() = when (this) {
        Kind.Link -> R.drawable.ic_link
        Kind.Password -> R.drawable.ic_key
        Kind.Card -> R.drawable.ic_card
        Kind.Document -> R.drawable.ic_document
        Kind.Identity -> R.drawable.ic_id
    }
private val tileOrder = listOf(Kind.Password, Kind.Card, Kind.Link, Kind.Document, Kind.Identity)
private val privateKeyboard =
    KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password)
private val numberKeyboard =
    KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.NumberPassword)

@Composable
fun Dashboard(vm: VaultViewModel, biometric: (Boolean) -> Unit) {
    val index = vm.index ?: return
    val colors = MaterialTheme.colorScheme
    val search = rememberTextFieldState()
    var filter by remember { mutableStateOf<Kind?>(null) }
    var adding by remember { mutableStateOf(false) }
    var version by remember { mutableIntStateOf(0) }
    val query = search.text.toString().trim()
    val counts = remember(version) { index.counts() }
    val results = remember(query, filter, version) { index.search(query, filter) }
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    LaunchedEffect(query) { vm.touch() }

    Scaffold(modifier = Modifier.nestedScroll(scroll.nestedScrollConnection), topBar = {
        LargeTopAppBar(
            title = { Text("Krypton") }, actions = {
                IconButton(onClick = {
                    vm.page = Page.Settings
                }) {
                    Icon(painterResource(R.drawable.ic_settings), "Settings")
                }
                IconButton(onClick = vm::lock) {
                    Icon(
                        painterResource(R.drawable.ic_lock_outline),
                        "Lock vault",
                        Modifier.size(20.dp, 24.dp)
                    )
                }
            }, expandedHeight = 128.dp, colors = TopAppBarDefaults.topAppBarColors(
                containerColor = colors.surface, scrolledContainerColor = colors.surface
            ), scrollBehavior = scroll
        )
    }, floatingActionButton = {
        ExtendedFloatingActionButton(
            text = { Text("Add item") },
            icon = { Icon(painterResource(R.drawable.ic_add), "Add item") },
            expanded = scroll.state.collapsedFraction < 0.5f,
            onClick = { adding = true })
    }) { inner ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(inner)
                .imePadding(),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp)
        ) {
            item {
                TextField(
                    search,
                    Modifier.fillMaxWidth(),
                    placeholder = { Text("Search your vault") },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_search), null) },
                    keyboardOptions = privateKeyboard,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    shape = CircleShape,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = colors.surfaceContainerHigh,
                        unfocusedContainerColor = colors.surfaceContainerHigh,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    )
                )
            }
            if (query.isEmpty()) item {
                Column(Modifier.padding(top = 16.dp), Arrangement.spacedBy(8.dp)) {
                    tileOrder.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { kind ->
                                Tile(kind, counts[kind] ?: 0, filter == kind, Modifier.weight(1f)) {
                                    filter = if (filter == kind) null else kind
                                }
                            }
                        }
                    }
                }
            }
            item {
                Header(if (query.isNotEmpty()) "Results" else filter?.label ?: "Recent")
                if (results.isEmpty()) Text(
                    if (query.isEmpty()) "Nothing saved yet" else "No matches",
                    Modifier.padding(16.dp),
                    colors.onSurfaceVariant
                )
                else Group {
                    results.forEach { item ->
                        key(item.id) {
                            val (container, content) = item.kind.colors()
                            Entry(
                                item.title, item.tags.ifEmpty { item.kind.label }, leading = {
                                    Box(
                                        Modifier
                                            .size(40.dp)
                                            .background(container, CircleShape),
                                        Alignment.Center
                                    ) {
                                        Icon(
                                            painterResource(item.kind.icon),
                                            null,
                                            Modifier.size(20.dp),
                                            content
                                        )
                                    }
                                }, onClick = when (item.kind) {
                                    Kind.Password -> ({ vm.page = Page.Password(item) })
                                    Kind.Link -> ({ vm.page = Page.Link(item) })
                                    Kind.Card -> ({ vm.page = Page.Card(item) })
                                    Kind.Document -> ({ vm.page = Page.Document(item) })
                                    Kind.Identity -> ({ vm.page = Page.Id(item) })
                                }
                            )
                        }
                    }
                }
            }
            if (query.isEmpty()) item {
                Header("Security")
                Group {
                    if (vm.biometricSupported) Entry(
                        "Biometric unlock", "Use your fingerprint or face", trailing = {
                            Switch(
                                vm.biometricOn,
                                { if (it) biometric(true) else vm.turnOffBiometrics() })
                        })
                    Entry("Auto-lock", "When you leave, or after 2 minutes idle")
                    Entry("Screen capture", "Blocked")
                }
            }
        }
    }

    if (adding) AddSheet(vm, onDismiss = { adding = false }) { version++; adding = false }
}

@Composable
private fun Tile(
    kind: Kind, count: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit
) {
    val (container, content) = kind.colors()
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = container,
        contentColor = content,
        border = if (selected) BorderStroke(2.dp, content) else null
    ) {
        Column(Modifier.padding(16.dp)) {
            Icon(painterResource(kind.icon), null)
            Spacer(Modifier.height(24.dp))
            Text(kind.label, style = MaterialTheme.typography.titleMedium)
            Text(
                if (count == 1) "1 item" else "$count items",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun AddSheet(vm: VaultViewModel, onDismiss: () -> Unit, onSaved: () -> Unit) {
    var kind by remember { mutableStateOf(Kind.Password) }
    val title = rememberTextFieldState()
    val tags = rememberTextFieldState()
    val user = remember { TextFieldState() }
    val password = remember { TextFieldState() }
    var generating by remember { mutableStateOf(false) }
    val website = remember { TextFieldState() }
    val notes = remember { TextFieldState() }
    val address = remember { TextFieldState() }
    var addressError by remember { mutableStateOf<String?>(null) }
    val number = remember { TextFieldState() }
    val holder = remember { TextFieldState() }
    val expiry = remember { TextFieldState() }
    val cvv = remember { TextFieldState() }
    var cardError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    var picked by remember { mutableStateOf<Uri?>(null) }
    var docError by remember { mutableStateOf<String?>(null) }
    var idType by remember { mutableStateOf(IdType.AADHAAR) }
    var typePicked by remember { mutableStateOf(false) }
    val idFields = remember { mutableMapOf<String, TextFieldState>() }
    var idError by remember { mutableStateOf<String?>(null) }
    var scanning by remember { mutableStateOf(false) }
    var scanned by remember { mutableStateOf<ByteArray?>(null) }
    val latestScan by rememberUpdatedState(scanned)
    DisposableEffect(Unit) { onDispose { latestScan?.fill(0) } }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        vm.cancelExpectLeave()
        if (uri != null) {
            picked = uri; docError = null
            if (title.text.isBlank()) title.setTextAndPlaceCursorAtEnd(vm.documentInfo(uri).first)
        }
    }

    LaunchedEffect(
        title.text.toString(), tags.text.toString(), user.text.length, password.text.length
    ) { vm.touch() }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        NoAutofill()
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp), Arrangement.spacedBy(12.dp)
        ) {
            Text("Add item", style = MaterialTheme.typography.headlineSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tileOrder.forEach { FilterChip(kind == it, { kind = it }, { Text(it.label) }) }
            }
            OutlinedTextField(
                title,
                Modifier.fillMaxWidth(),
                label = { Text("Title") },
                keyboardOptions = privateKeyboard,
                lineLimits = TextFieldLineLimits.SingleLine
            )
            OutlinedTextField(
                tags,
                Modifier.fillMaxWidth(),
                label = { Text("Tags") },
                supportingText = { Text("Don't put passwords or card numbers here") },
                keyboardOptions = privateKeyboard,
                lineLimits = TextFieldLineLimits.SingleLine
            )
            if (kind == Kind.Password) {
                OutlinedTextField(
                    user,
                    Modifier.fillMaxWidth(),
                    label = { Text("Username") },
                    keyboardOptions = privateKeyboard,
                    lineLimits = TextFieldLineLimits.SingleLine
                )
                OutlinedSecureTextField(
                    password,
                    Modifier.fillMaxWidth(),
                    label = { Text("Password") },
                    textObfuscationMode = TextObfuscationMode.Hidden
                )
                OutlinedTextField(
                    website,
                    Modifier.fillMaxWidth(),
                    label = { Text("Website") },
                    keyboardOptions = privateKeyboard,
                    lineLimits = TextFieldLineLimits.SingleLine
                )
                OutlinedTextField(
                    notes,
                    Modifier.fillMaxWidth(),
                    label = { Text("Notes") },
                    keyboardOptions = privateKeyboard
                )
                TextButton(onClick = {
                    val chars = PasswordGenerator.generate(20)
                    password.setTextAndPlaceCursorAtEnd(String(chars))
                    chars.fill(' ')
                }) { Text("Generate strong password") }
            }
            if (kind == Kind.Link) {
                OutlinedTextField(
                    state = address,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Web address") },
                    isError = addressError != null,
                    supportingText = addressError?.let { { Text(it) } },
                    keyboardOptions = privateKeyboard,
                    lineLimits = TextFieldLineLimits.SingleLine
                )
                OutlinedTextField(
                    state = notes,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Notes") },
                    keyboardOptions = privateKeyboard
                )
            }
            if (kind == Kind.Card) {
                val digits = CardRules.normalize(number.text.toString())
                OutlinedTextField(
                    state = number,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Card number") },
                    isError = cardError != null,
                    supportingText = {
                        Text(
                            cardError ?: when {
                                digits.isEmpty() -> "Digits only"
                                CardRules.valid(digits) -> "${CardRules.brand(digits).label} · looks valid"
                                else -> CardRules.brand(digits).label
                            }
                        )
                    },
                    keyboardOptions = numberKeyboard,
                    lineLimits = TextFieldLineLimits.SingleLine
                )
                OutlinedTextField(
                    state = holder,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Cardholder name") },
                    keyboardOptions = privateKeyboard,
                    lineLimits = TextFieldLineLimits.SingleLine
                )
                OutlinedTextField(
                    state = expiry,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Expiry (MM/YY)") },
                    keyboardOptions = privateKeyboard,
                    lineLimits = TextFieldLineLimits.SingleLine
                )
                if (vm.settings.flag(Pref.StoreCVV)) OutlinedSecureTextField(
                    state = cvv,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Security code") },
                    keyboardOptions = numberKeyboard,
                    textObfuscationMode = TextObfuscationMode.Hidden
                )
                OutlinedTextField(
                    state = notes,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Notes") },
                    keyboardOptions = privateKeyboard
                )
            }
            if (kind == Kind.Document) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = { scanning = true }, enabled = !vm.importing
                    ) { Text(if (scanned == null) "Scan" else "Scan again") }
                    OutlinedButton(
                        onClick = {
                            vm.expectLeave()
                            picker.launch(arrayOf("image/*"))
                        }, enabled = !vm.importing
                    ) {
                        Text(text = if (picked == null) "Choose image" else "Choose another")
                    }
                }
                if (scanned != null) Text(
                    text = "Scan ready · ${
                        Formatter.formatShortFileSize(
                            context, scanned!!.size.toLong()
                        )
                    }", style = MaterialTheme.typography.bodyMedium
                )
                else picked?.let { uri ->
                    val (name, size) = remember(uri) { vm.documentInfo(uri) }
                    Text(
                        text = "$name · ${
                            if (size >= 0) Formatter.formatShortFileSize(
                                context, size
                            ) else "size unknown"
                        }", style = MaterialTheme.typography.bodyMedium
                    )
                }
                OutlinedTextField(
                    state = notes,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Notes") },
                    keyboardOptions = privateKeyboard
                )
                docError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (vm.importing) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            if (scanning) ScanDialog(vm, onClose = { scanning = false }) { jpeg ->
                scanned?.fill(0)
                scanned = jpeg
                picked = null
                scanning = false
                if (title.text.isBlank()) title.setTextAndPlaceCursorAtEnd(
                    "Scan " + SimpleDateFormat(
                        "d MMM", Locale.getDefault()
                    ).format(Date())
                )
            }
            if (kind == Kind.Identity) {
                val numberText = idFields.getOrPut("number") { TextFieldState() }.text.toString()
                val suggested = IdRules.suggest(numberText)
                LaunchedEffect(suggested) {
                    if (!typePicked && suggested != null) idType = suggested
                }

                Text(
                    "Document type",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IdTemplates.types.forEach { t ->
                        FilterChip(
                            idType == t,
                            { idType = t; typePicked = true },
                            { Text(t.label) })
                    }
                }
                if (suggested != null && suggested != idType) Text(
                    "This number looks like a ${suggested.label.lowercase()}",
                    color = MaterialTheme.colorScheme.primary
                )

                IdTemplates.fields(idType).forEach { f ->
                    val state = idFields.getOrPut(f.key) { TextFieldState() }
                    val isNumber = f.key == "number" && numberText.isNotBlank()
                    val bad =
                        isNumber && IdRules.blocking(idType) && !IdRules.valid(idType, numberText)
                    val hint: (@Composable () -> Unit)? = when {
                        isNumber -> ({
                            Text(
                                when {
                                    IdRules.valid(idType, numberText) -> "Looks valid"
                                    IdRules.blocking(idType) -> "Doesn't look right"
                                    else -> "Format not recognised, you can still save it"
                                }
                            )
                        })

                        f.kind == FieldKind.Date -> ({ Text("DD/MM/YYYY") })
                        else -> null
                    }
                    OutlinedTextField(
                        state,
                        Modifier.fillMaxWidth(),
                        label = { Text(f.label) },
                        isError = bad,
                        supportingText = hint,
                        keyboardOptions = privateKeyboard,
                        lineLimits = if (f.kind == FieldKind.Multiline) TextFieldLineLimits.MultiLine(
                            minHeightInLines = 2
                        ) else TextFieldLineLimits.SingleLine
                    )
                }
                idError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }

            Button(
                onClick = onClick@{
                    val name = title.text.toString().trim()
                    val labels = tags.text.toString().trim()
                    when (kind) {
                        Kind.Password -> vm.savePassword(
                            name,
                            labels,
                            Credentials(user.utf8(), password.utf8(), website.utf8(), notes.utf8())
                        )

                        Kind.Link -> {
                            val problem = vm.saveLink(
                                name, labels, address.text.toString(), notes.text.toString()
                            )
                            if (problem != null) {
                                addressError = problem; return@onClick
                            }
                        }

                        Kind.Card -> {
                            val problem = vm.saveCard(
                                name,
                                labels,
                                holder.text.toString(),
                                number.text.toString(),
                                expiry.text.toString(),
                                cvv.text.toString(),
                                notes.text.toString()
                            )
                            if (problem != null) {
                                cardError = problem; return@onClick
                            }
                        }

                        Kind.Document -> {
                            val scan = scanned
                            val done: (String?) -> Unit = { err ->
                                if (err == null) {
                                    scan?.fill(0); scanned = null; onSaved()
                                } else docError = err
                            }
                            if (scan != null) vm.importScan(
                                scan,
                                name,
                                labels,
                                notes.text.toString(),
                                done
                            )
                            else vm.importDocument(
                                picked ?: return@onClick,
                                name,
                                labels,
                                notes.text.toString(),
                                done
                            )
                            return@onClick
                        }

                        Kind.Identity -> {
                            val values = IdTemplates.fields(idType)
                                .associate { it.key to (idFields[it.key]?.text?.toString() ?: "") }
                            val problem =
                                vm.saveId(name.ifBlank { idType.label }, labels, idType, values)
                            if (problem != null) {
                                idError = problem; return@onClick
                            }
                        }
                    }
                    onSaved()
                },
                enabled = title.text.isNotBlank() && (kind != Kind.Password || password.text.isNotEmpty()) && (kind != Kind.Link || address.text.isNotEmpty()) && (kind != Kind.Card || (number.text.isNotEmpty() && expiry.text.isNotEmpty()) && (kind != Kind.Document || ((picked != null || scanned != null) && !vm.importing)) && (kind != Kind.Identity || (idFields["name"]?.text?.isNotBlank() == true && idFields["number"]?.text?.isNotBlank() == true))),
                modifier = Modifier.align(Alignment.End)
            ) { Text("Save") }
            if (generating) GeneratorDialog(vm.settings, { generating = false }) { chars ->
                password.setTextAndPlaceCursorAtEnd(String(chars)); chars.fill(' '); generating =
                false
            }
        }
    }
}

@Composable
internal fun Header(text: String) = Text(
    text,
    Modifier.padding(start = 16.dp, top = 24.dp, bottom = 12.dp),
    MaterialTheme.colorScheme.primary,
    style = MaterialTheme.typography.titleSmall
)

@Composable
internal fun Group(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.clip(RoundedCornerShape(24.dp)), Arrangement.spacedBy(2.dp), content = content)

@Composable
internal fun Entry(
    title: String,
    summary: String,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) = Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(4.dp)) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 72.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        Arrangement.spacedBy(16.dp),
        Alignment.CenterVertically
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        trailing?.invoke()
    }
}