@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)

package org.apwlabs.krypton

import android.net.Uri
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import org.apwlabs.krypton.crypto.CardRules
import org.apwlabs.krypton.crypto.IdRules
import org.apwlabs.krypton.data.Credentials
import org.apwlabs.krypton.data.FieldKind
import org.apwlabs.krypton.data.IdTemplates
import org.apwlabs.krypton.data.Kind
import org.apwlabs.krypton.scan.ScanDialog
import org.apwlabs.krypton.ui.IdFace
import org.apwlabs.krypton.ui.PaymentCard
import org.apwlabs.krypton.ui.theme.colors

private class Option(val kind: Kind, val title: String, val subtitle: String)

private val options = listOf(
    Option(kind = Kind.Password, title = "Password", subtitle = "Logins and secrets"),
    Option(kind = Kind.Card, title = "Card", subtitle = "Credit and debit cards"),
    Option(kind = Kind.Identity, title = "ID", subtitle = "Aadhaar, PAN, licence and more"),
    Option(kind = Kind.Link, title = "Link", subtitle = "Private web addresses"),
    Option(kind = Kind.Document, title = "Document", subtitle = "Scanned or picked images"),
)

private fun heading(k: Kind) = when (k) {
    Kind.Password -> "New password"; Kind.Card -> "New card"; Kind.Identity -> "New ID"
    Kind.Link -> "New link"; Kind.Document -> "New document"
}

@Composable
fun AddPage(vm: VaultViewModel) {
    var kind by remember { mutableStateOf<Kind?>(null) }
    BackHandler(kind != null && !vm.importing) { kind = null }
    AnimatedContent(kind, label = "add", transitionSpec = {
        val forward = targetState != null
        (fadeIn() + slideInHorizontally { if (forward) it / 5 else -it / 5 }) togetherWith (fadeOut() + slideOutHorizontally { if (forward) -it / 5 else it / 5 })
    }) { k ->
        if (k == null) Chooser(vm) { kind = it } else AddForm(vm, k) { kind = null }
    }
}

@Composable
private fun Chooser(vm: VaultViewModel, onPick: (Kind) -> Unit) {
    val scroll =
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(state = rememberTopAppBarState())
    Scaffold(modifier = Modifier.nestedScroll(scroll.nestedScrollConnection), topBar = {
        LargeTopAppBar(
            title = { Text(text = "Add to vault") },
            expandedHeight = 128.dp,
            scrollBehavior = scroll,
            navigationIcon = {
                IconButton(onClick = {
                    vm.page = Page.Home
                }) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_back),
                        contentDescription = "Back"
                    )
                }
            })
    }) { inner ->
        Column(
            modifier = Modifier
                .padding(paddingValues = inner)
                .verticalScroll(state = rememberScrollState())
                .padding(start = 16.dp, top = 0.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "What would you like to keep safe?",
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge
            )
            options.chunked(size = 2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { o ->
                        OptionTile(
                            o, modifier = Modifier.weight(1f)
                        ) { onPick(o.kind) }
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionTile(o: Option, modifier: Modifier, onClick: () -> Unit) {
    val (container, content) = o.kind.colors()
    Surface(
        onClick,
        modifier.heightIn(min = 156.dp),
        shape = RoundedCornerShape(28.dp),
        color = container,
        contentColor = content
    ) {
        Box {
            Icon(
                painter = painterResource(id = o.kind.icon),
                contentDescription = null,
                modifier = Modifier
                    .size(120.dp)
                    .align(Alignment.BottomEnd)
                    .offset(28.dp, 28.dp)
                    .alpha(0.14f)
            )
            Column(modifier = Modifier.padding(all = 20.dp)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(color = content.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = o.kind.icon),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = o.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = o.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.alpha(0.8f)
                )
            }
        }
    }
}

@Composable
private fun Hero(kind: Kind, text: String) {
    val (container, content) = kind.colors()
    Surface(shape = RoundedCornerShape(size = 28.dp), color = container, contentColor = content) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Icon(
                painter = painterResource(id = kind.icon),
                contentDescription = null,
                modifier = Modifier
                    .size(110.dp)
                    .align(Alignment.CenterEnd)
                    .offset(x = 24.dp)
                    .alpha(0.14f)
            )
            Row(
                modifier = Modifier.padding(all = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(color = content.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = kind.icon),
                        contentDescription = null,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    text = text,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun Field(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    keyboard: androidx.compose.foundation.text.KeyboardOptions = privateKeyboard,
    multiline: Boolean = false
) = OutlinedTextField(
    state,
    modifier.fillMaxWidth(),
    label = { Text(label) },
    supportingText = hint?.let { { Text(it) } },
    keyboardOptions = keyboard,
    shape = RoundedCornerShape(12.dp),
    lineLimits = if (multiline) TextFieldLineLimits.MultiLine(minHeightInLines = 2) else TextFieldLineLimits.SingleLine
)

@Composable
private fun AddForm(vm: VaultViewModel, kind: Kind, onBack: () -> Unit) {
    val context = LocalContext.current
    val c = MaterialTheme.colorScheme
    val title = remember { TextFieldState() }
    val tags = remember { TextFieldState() }
    val notes = remember { TextFieldState() }
    val user = remember { TextFieldState() }
    val password = remember { TextFieldState() }
    val website = remember { TextFieldState() }
    val address = remember { TextFieldState() }
    val number = remember { TextFieldState() }
    val holder = remember { TextFieldState() }
    val expiry = remember { TextFieldState() }
    val cvv = remember { TextFieldState() }
    val idFields = remember {
        mutableMapOf<String, TextFieldState>().also { m ->
            IdRules.Type.entries.flatMap { IdTemplates.fields(it) }
                .forEach { m.getOrPut(it.key) { TextFieldState() } }
        }
    }
    var idType by remember { mutableStateOf(IdRules.Type.AADHAAR) }
    var typePicked by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    var generating by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf<Uri?>(null) }
    var scanned by remember { mutableStateOf<ByteArray?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val focus = remember { FocusRequester() }
    val latestScan by rememberUpdatedState(scanned)
    DisposableEffect(Unit) { onDispose { latestScan?.fill(0) } }

    LaunchedEffect(Unit) {
        snapshotFlow {
            listOf(
                title.text.length,
                tags.text.length,
                notes.text.length,
                user.text.length,
                password.text.length,
                website.text.length,
                address.text.length,
                number.text.length,
                holder.text.length,
                expiry.text.length,
                cvv.text.length
            )
        }.collect { vm.touch(); error = null }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        vm.cancelExpectLeave()
        if (uri != null) {
            scanned?.fill(0); scanned = null; picked = uri; error = null
            if (title.text.isBlank()) title.setTextAndPlaceCursorAtEnd(vm.documentInfo(uri).first)
        }
    }

    val canSave = !vm.importing && when (kind) {
        Kind.Password -> title.text.isNotBlank() && password.text.isNotEmpty()
        Kind.Link -> title.text.isNotBlank() && address.text.isNotEmpty()
        Kind.Card -> title.text.isNotBlank() && number.text.isNotEmpty() && expiry.text.isNotEmpty()
        Kind.Identity -> idFields.getValue("name").text.isNotBlank() && idFields.getValue("number").text.isNotBlank()
        Kind.Document -> title.text.isNotBlank() && (picked != null || scanned != null)
    }

    fun save() {
        val name = title.text.toString().trim()
        val labels = tags.text.toString().trim()
        when (kind) {
            Kind.Password -> {
                vm.savePassword(
                    title = name,
                    tags = labels,
                    entry = Credentials(user.utf8(), password.utf8(), website.utf8(), notes.utf8())
                )
                vm.page = Page.Home
            }

            Kind.Link -> {
                val problem = vm.saveLink(
                    title = name, tags = labels, address.text.toString(), notes.text.toString()
                )
                if (problem != null) error = problem else vm.page = Page.Home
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
                if (problem != null) error = problem else vm.page = Page.Home
            }

            Kind.Identity -> {
                val values = IdTemplates.fields(idType)
                    .associate { it.key to idFields.getValue(it.key).text.toString() }
                val problem = vm.saveId(name.ifBlank { idType.label }, labels, idType, values)
                if (problem != null) error = problem else vm.page = Page.Home
            }

            Kind.Document -> {
                val scan = scanned
                val done: (String?) -> Unit = { err ->
                    if (err == null) {
                        scan?.fill(0); scanned = null; vm.page = Page.Home
                    } else error = err
                }
                if (scan != null) vm.importScan(scan, name, labels, notes.text.toString(), done)
                else vm.importDocument(picked ?: return, name, labels, notes.text.toString(), done)
            }
        }
    }

    Scaffold(modifier = Modifier.imePadding(), topBar = {
        TopAppBar(title = { Text(text = heading(kind)) }, navigationIcon = {
            IconButton(onClick = { if (!vm.importing) onBack() }) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_back), contentDescription = "Back"
                )
            }
        })
    }, bottomBar = {
        Surface(color = c.surface) {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                error?.let {
                    Text(
                        text = it, color = c.error, style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (vm.importing) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = { save() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    enabled = canSave,
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(text = "Save to vault", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }) { inner ->
        NoAutofill()
        Column(
            modifier = Modifier
                .padding(paddingValues = inner)
                .verticalScroll(state = rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            when (kind) {
                Kind.Card -> {
                    val digits = CardRules.normalize(number.text.toString())
                    PaymentCard(
                        brand = CardRules.brand(digits),
                        number = if (digits.isEmpty()) null else CardRules.format(digits),
                        holder = holder.text.toString(),
                        expiry = expiry.text.toString().ifBlank { null })
                }

                Kind.Identity -> IdFace(
                    type = idType,
                    title = "",
                    number = idFields.getValue("number").text.toString(),
                    name = idFields.getValue("name").text.toString(),
                    dob = idFields.getValue("dob").text.toString()
                )

                Kind.Password -> Hero(
                    kind = kind,
                    text = "Saved encrypted. It stays hidden until you reveal it and confirm."
                )

                Kind.Link -> Hero(kind = kind, text = "The address stays hidden until you show it.")
                Kind.Document -> Hero(
                    kind = kind,
                    text = "The file is encrypted straight from the picker or the scanner."
                )
            }

            Field(state = title, label = if (kind == Kind.Identity) "Title (optional)" else "Title")

            when (kind) {
                Kind.Password -> {
                    Field(state = user, label = "Username")
                    SecretField(
                        state = password,
                        label = "Password",
                        visible = visible,
                        onToggle = { visible = !visible },
                        error = null,
                        focus = focus
                    ) {}
                    TextButton(onClick = {
                        generating = true
                    }) { Text(text = "Generate a strong password") }
                    Field(
                        state = website,
                        label = "Website or app",
                        hint = "For autofill, use example.com or android:com.example.app"
                    )
                    Field(state = notes, label = "Notes", multiline = true)
                }

                Kind.Link -> {
                    Field(
                        state = address,
                        label = "Web address",
                        hint = "Only web addresses can be saved"
                    )
                    Field(state = notes, label = "Notes", multiline = true)
                }

                Kind.Card -> {
                    val digits = CardRules.normalize(number.text.toString())
                    Field(
                        state = number,
                        label = "Card number",
                        keyboard = numberKeyboard,
                        hint = when {
                            digits.isEmpty() -> "Digits only"
                            CardRules.valid(digits) -> "${CardRules.brand(digits).label} · looks valid"
                            else -> CardRules.brand(digits).label
                        }
                    )
                    Field(state = holder, label = "Cardholder name")
                    Field(state = expiry, label = "Expiry (MM/YY)")
                    if (vm.settings.flag(Pref.StoreCVV)) OutlinedSecureTextField(
                        state = cvv,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Security code") },
                        keyboardOptions = numberKeyboard,
                        textObfuscationMode = TextObfuscationMode.Hidden,
                        shape = RoundedCornerShape(12.dp)
                    )
                    Field(notes, "Notes", multiline = true)
                }

                Kind.Identity -> {
                    val numberText = idFields.getValue("number").text.toString()
                    val suggested = IdRules.suggest(numberText)
                    LaunchedEffect(suggested) {
                        if (!typePicked && suggested != null) idType = suggested
                    }
                    Text(
                        text = "Document type",
                        style = MaterialTheme.typography.titleSmall,
                        color = c.primary
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IdTemplates.types.forEach { t ->
                            FilterChip(
                                selected = idType == t,
                                onClick = { idType = t; typePicked = true },
                                label = { Text(t.label) })
                        }
                    }
                    if (suggested != null && suggested != idType) Text(
                        text = "This number looks like a ${suggested.label.lowercase()}",
                        color = c.primary
                    )
                    IdTemplates.fields(idType).forEach { f ->
                        val state = idFields.getValue(f.key)
                        val isNumber = f.key == "number" && numberText.isNotBlank()
                        val bad = isNumber && IdRules.blocking(idType) && !IdRules.valid(
                            idType, numberText
                        )
                        OutlinedTextField(
                            state = state,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(f.label) },
                            isError = bad,
                            supportingText = when {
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
                            },
                            keyboardOptions = privateKeyboard,
                            shape = RoundedCornerShape(12.dp),
                            lineLimits = if (f.kind == FieldKind.Multiline) TextFieldLineLimits.MultiLine(
                                minHeightInLines = 2
                            ) else TextFieldLineLimits.SingleLine
                        )
                    }
                }

                Kind.Document -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = { scanning = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp),
                            enabled = !vm.importing
                        ) {
                            Text(text = if (scanned == null) "Scan" else "Scan again")
                        }
                        OutlinedButton(
                            onClick = { vm.expectLeave(); picker.launch(arrayOf("image/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp),
                            enabled = !vm.importing
                        ) {
                            Text(text = if (picked == null) "Choose image" else "Choose another")
                        }
                    }
                    val scan = scanned
                    if (scan != null) Text(
                        text = "Scan ready · ${
                            Formatter.formatShortFileSize(
                                context, scan.size.toLong()
                            )
                        }"
                    )
                    else picked?.let { uri ->
                        val (name, size) = remember(uri) { vm.documentInfo(uri) }
                        Text(
                            text = "$name · ${
                                if (size >= 0) Formatter.formatShortFileSize(
                                    context, size
                                ) else "size unknown"
                            }"
                        )
                    }
                    Field(notes, "Notes", multiline = true)
                }
            }

            Field(tags, "Tags", hint = "Don't put passwords or card numbers here")
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (generating) GeneratorDialog(vm.settings, { generating = false }) { chars ->
        password.setTextAndPlaceCursorAtEnd(String(chars))
        chars.fill(' ')
        visible = true
        generating = false
    }
    if (scanning) ScanDialog(vm, onClose = { scanning = false }) { jpeg ->
        scanned?.fill(0)
        scanned = jpeg
        picked = null

        scanning = false
        error = null
        if (title.text.isBlank()) title.setTextAndPlaceCursorAtEnd(
            "Scan " + java.text.SimpleDateFormat(
                "d MMM", java.util.Locale.getDefault()
            ).format(java.util.Date())
        )
    }
}