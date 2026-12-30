@file:OptIn(
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class
)

package org.apwlabs.krypton

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.pm.PackageInfoCompat

private object AboutColors {
    val Background = Color(0xFF140C0B)
    val OnBackground = Color(0xFFF6DEDB)
    val OnVariant = Color(0xFFD8C2BE)
    val Surface = Color(0xFF221817)
    val SurfaceHigh = Color(0xFF2E2221)
    val Accent = Color(0xFFFFB4A8)
    val OnAccent = Color(0xFF561E18)
    val Hero = Color(0xFF93201A)
    val OnHero = Color(0xFFFFE2DE)
    val HeroDark = Color(0xFF6D1511)
    val Peach = Color(0xFFFFB68A)
    val OnPeach = Color(0xFF4F2500)
    val Purple = Color(0xFF4F3358)
    val OnPurple = Color(0xFFF3D9FF)
    val Blue = Color(0xFF2A4270)
    val OnBlue = Color(0xFFD8E2FF)
    val BlueInk = Color(0xFF14294F)
}

@Composable
private fun flex(size: Int, weight: Int, line: Int): TextStyle {
    val family = remember(size, weight) {
        FontFamily(
            Font(
                resId = R.font.roboto_flex,
                weight = FontWeight(weight),
                variationSettings = FontVariation.Settings(
                    FontVariation.weight(weight),
                    FontVariation.opticalSizing(size.sp)
                )
            )
        )
    }
    return TextStyle(
        fontFamily = family,
        fontWeight = FontWeight(weight),
        fontSize = size.sp,
        lineHeight = line.sp,
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.None
        )
    )
}

private class Contributor(
    val name: String,
    val role: String,
    val githubUrl: String? = null
)

private val contributors = listOf(
    Contributor(
        name = "Shabd Vasudeva",
        role = "Developer · APW Labs",
        githubUrl = "https://github.com/shabdvasudeva"
    ),
    Contributor(
        name = "Sameer Al Sahab",
        role = "Developer · APW Labs",
        githubUrl = "https://github.com/SameerAlSahab"
    ),
    Contributor(
        name = "M4TRX",
        role = "Designer · APW Labs",
        githubUrl = "https://github.com/m4trxx"
    )
)

private val security = listOf(
    "No internet access" to "This app can't send your data anywhere",
    "Encryption" to "Argon2id, AES-256-GCM and SQLCipher",
    "Screen capture" to "Screenshots and recent previews are blocked"
)

private val libraries = listOf(
    "libsodium" to "Argon2id key derivation · ISC license",
    "SQLCipher" to "Encrypted database · BSD-style license",
    "Jetpack Compose and Material 3" to "User interface · Apache 2.0",
    "AndroidX Biometric" to "Fingerprint and face unlock · Apache 2.0"
)

private fun openUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    }
}

@Composable
fun AboutPage(vm: VaultViewModel) {
    val context = LocalContext.current
    val info = remember { context.packageManager.getPackageInfo(context.packageName, 0) }
    val version = "${info.versionName ?: "1.0"} (${PackageInfoCompat.getLongVersionCode(info)})"
    var showRisingSheet by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = AboutColors.Background,
        contentColor = AboutColors.OnBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues = innerPadding)
                .verticalScroll(state = rememberScrollState())
                .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(space = 10.dp)
        ) {
            TopRow(onBack = { vm.page = Page.Home })
            HeroCard(
                version = version,
                packageName = context.packageName,
                onClick = { openUrl(context = context, url = "https://github.com//Krypton") }
            )
            MadeByCard(
                onClick = { openUrl(context = context, url = "https://github.com/apwlabs") }
            )

            SectionTitle(text = stringResource(id = R.string.about_section_dev_team))
            contributors.forEach { person ->
                DeveloperCard(
                    person = person,
                    onClick = person.githubUrl?.let { url -> { openUrl(context = context, url = url) } }
                )
            }

            SectionTitle(text = stringResource(id = R.string.about_section_collaborators))
            CollaboratorCard(
                onClick = { showRisingSheet = true }
            )

            SectionTitle(text = stringResource(id = R.string.about_section_privacy))
            GroupedRows(items = security)

            SectionTitle(text = stringResource(id = R.string.about_section_opensource))
            GroupedRows(items = libraries)
        }
    }

    if (showRisingSheet) {
        RisingOSBottomSheet(
            onDismiss = { showRisingSheet = false },
            onOpenUrl = { url ->
                showRisingSheet = false
                openUrl(context = context, url = url)
            }
        )
    }
}

@Composable
private fun RisingOSBottomSheet(
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = AboutColors.Surface,
        contentColor = AboutColors.OnBackground,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = AboutColors.OnVariant
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = 32.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(space = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 14.dp)
            ) {
                Initial(
                    letter = "R",
                    width = 48.dp,
                    height = 48.dp,
                    shape = CircleShape,
                    container = AboutColors.OnBlue,
                    content = AboutColors.BlueInk,
                    style = flex(size = 22, weight = 800, line = 26)
                )
                Column(modifier = Modifier.weight(weight = 1f)) {
                    Text(
                        text = "Team RisingOS",
                        style = flex(size = 22, weight = 800, line = 26)
                    )
                    Text(
                        text = "Choose destination to open",
                        color = AboutColors.OnVariant,
                        style = flex(size = 14, weight = 400, line = 18)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(space = 10.dp)) {
                DestinationOption(
                    title = "GitHub Organisation",
                    subtitle = "https://github.com/RisingOS-Revived/",
                    iconRes = R.drawable.ic_open,
                    iconContainer = AboutColors.Blue,
                    iconContent = AboutColors.OnBlue,
                    onClick = { onOpenUrl("https://github.com/RisingOS-Revived/") }
                )
                DestinationOption(
                    title = "Telegram Channel",
                    subtitle = "https://t.me/RisingRevived",
                    iconRes = R.drawable.ic_open,
                    iconContainer = AboutColors.Purple,
                    iconContent = AboutColors.OnPurple,
                    onClick = { onOpenUrl("https://t.me/RisingRevived") }
                )
            }
        }
    }
}

@Composable
private fun DestinationOption(
    title: String,
    subtitle: String,
    iconRes: Int,
    iconContainer: Color,
    iconContent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(size = 20.dp),
        color = AboutColors.SurfaceHigh,
        contentColor = AboutColors.OnBackground
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space = 14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(size = 42.dp)
                    .background(color = iconContainer, shape = RoundedCornerShape(size = 14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(size = 20.dp),
                    tint = iconContent
                )
            }
            Column(modifier = Modifier.weight(weight = 1f)) {
                Text(text = title, style = flex(size = 16, weight = 700, line = 20))
                Text(
                    text = subtitle,
                    color = AboutColors.OnVariant,
                    style = flex(size = 12, weight = 400, line = 15)
                )
            }
            Icon(
                painter = painterResource(id = R.drawable.ic_open),
                contentDescription = null,
                modifier = Modifier.size(size = 18.dp),
                tint = AboutColors.OnVariant
            )
        }
    }
}

@Composable
private fun TopRow(onBack: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = 12.dp)
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(size = 48.dp),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = AboutColors.SurfaceHigh,
                contentColor = AboutColors.OnBackground
            )
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_back),
                contentDescription = "Back",
                modifier = Modifier.size(size = 22.dp)
            )
        }
        Text(
            text = stringResource(id = R.string.about_title),
            modifier = Modifier.semantics { heading() },
            style = flex(size = 28, weight = 800, line = 33)
        )
    }
}

@Composable
private fun CardBox(
    color: Color,
    contentColor: Color,
    shape: Shape,
    horizontal: Dp,
    vertical: Dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(other = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        color = color,
        contentColor = contentColor,
        shape = shape
    ) {
        Column(
            modifier = Modifier.padding(horizontal = horizontal, vertical = vertical),
            content = content
        )
    }
}

@Composable
private fun HeroCard(
    version: String,
    packageName: String,
    onClick: () -> Unit
) {
    CardBox(
        color = AboutColors.Hero,
        contentColor = AboutColors.OnHero,
        shape = RoundedCornerShape(topStart = 56.dp, topEnd = 56.dp, bottomEnd = 56.dp, bottomStart = 16.dp),
        horizontal = 20.dp,
        vertical = 28.dp,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(space = 10.dp)
        ) {
            AppLogo()
            Text(text = "Krypton", style = flex(size = 40, weight = 800, line = 44))
            Text(text = "Your private vault", style = flex(size = 16, weight = 400, line = 19), textAlign = TextAlign.Center)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(space = 6.dp, alignment = Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(space = 6.dp)
            ) {
                Pill(text = "Version $version", container = AboutColors.Accent, content = AboutColors.OnAccent)
                Pill(text = packageName, container = AboutColors.HeroDark, content = AboutColors.OnHero)
            }
        }
    }
}

@Composable
private fun AppLogo() {
    Box(
        modifier = Modifier
            .size(size = 64.dp)
            .clip(shape = RoundedCornerShape(size = 22.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_background),
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun Pill(text: String, container: Color, content: Color) {
    Text(
        text = text,
        color = content,
        style = flex(size = 12, weight = 700, line = 14),
        modifier = Modifier
            .background(color = container, shape = RoundedCornerShape(size = 14.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp)
    )
}

@Composable
private fun MadeByCard(onClick: () -> Unit) {
    CardBox(
        color = AboutColors.Peach,
        contentColor = AboutColors.OnPeach,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 40.dp, bottomEnd = 40.dp, bottomStart = 40.dp),
        horizontal = 24.dp,
        vertical = 22.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(weight = 1f)) {
                Text(text = stringResource(id = R.string.about_made_by), style = flex(size = 13, weight = 700, line = 15))
                Text(text = stringResource(id = R.string.about_team_name), style = flex(size = 30, weight = 800, line = 36))
                Spacer(modifier = Modifier.height(height = 6.dp))
                Text(text = stringResource(id = R.string.about_team_description), style = flex(size = 14, weight = 400, line = 20))
            }
            Icon(
                painter = painterResource(id = R.drawable.ic_open),
                contentDescription = "Open APW Labs GitHub",
                modifier = Modifier.size(size = 20.dp),
                tint = AboutColors.OnPeach
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = AboutColors.Accent,
        style = flex(size = 14, weight = 700, line = 17),
        modifier = Modifier
            .padding(start = 8.dp, top = 12.dp, end = 8.dp)
            .semantics { heading() }
    )
}

@Composable
private fun DeveloperCard(
    person: Contributor,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = AboutColors.Surface, shape = RoundedCornerShape(size = 32.dp))
            .then(other = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 76.dp)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = 16.dp)
    ) {
        Initial(
            letter = person.name.take(n = 1).uppercase(),
            width = 52.dp,
            height = 54.dp,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 32.dp, bottomEnd = 24.dp, bottomStart = 32.dp),
            container = AboutColors.Purple,
            content = AboutColors.OnPurple,
            style = flex(size = 28, weight = 800, line = 33)
        )
        Column(modifier = Modifier.weight(weight = 1f)) {
            Text(text = person.name, style = flex(size = 20, weight = 800, line = 23))
            Text(text = person.role, color = AboutColors.OnVariant, style = flex(size = 13, weight = 400, line = 15))
        }
        if (onClick != null) {
            Icon(
                painter = painterResource(id = R.drawable.ic_open),
                contentDescription = "Open ${person.name}'s GitHub",
                modifier = Modifier.size(size = 18.dp),
                tint = AboutColors.OnVariant
            )
        }
    }
}

@Composable
private fun CollaboratorCard(onClick: () -> Unit) {
    CardBox(
        color = AboutColors.Blue,
        contentColor = AboutColors.OnBlue,
        shape = RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp, bottomEnd = 16.dp, bottomStart = 40.dp),
        horizontal = 22.dp,
        vertical = 22.dp,
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(space = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 14.dp)
                ) {
                    Initial(
                        letter = "R",
                        width = 56.dp,
                        height = 56.dp,
                        shape = CircleShape,
                        container = AboutColors.OnBlue,
                        content = AboutColors.BlueInk,
                        style = flex(size = 26, weight = 800, line = 30)
                    )
                    Text(text = "Team RisingOS", style = flex(size = 24, weight = 800, line = 28))
                }
                Icon(
                    painter = painterResource(id = R.drawable.ic_open),
                    contentDescription = "Open Team RisingOS options",
                    modifier = Modifier.size(size = 20.dp),
                    tint = AboutColors.OnBlue
                )
            }
            Text(text = "Customizable, Beautiful, Refined", style = flex(size = 18, weight = 500, line = 21))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                verticalArrangement = Arrangement.spacedBy(space = 6.dp)
            ) {
                Pill(text = "#RiseUP", container = AboutColors.OnBlue, content = AboutColors.BlueInk)
                Pill(text = "#Rising_forever", container = AboutColors.OnBlue, content = AboutColors.BlueInk)
            }
        }
    }
}

@Composable
private fun Initial(
    letter: String,
    width: Dp,
    height: Dp,
    shape: Shape,
    container: Color,
    content: Color,
    style: TextStyle
) {
    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .background(color = container, shape = shape)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center
    ) {
        Text(text = letter, color = content, style = style)
    }
}

@Composable
private fun GroupedRows(items: List<Pair<String, String>>) {
    Column(verticalArrangement = Arrangement.spacedBy(space = 3.dp)) {
        items.forEachIndexed { index, (title, summary) ->
            val top = if (index == 0) 24.dp else 6.dp
            val bottom = if (index == items.lastIndex) 24.dp else 6.dp
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = AboutColors.Surface, shape = RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom))
                    .semantics(mergeDescendants = true) {}
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(space = 2.dp)
            ) {
                Text(text = title, style = flex(size = 16, weight = 500, line = 19))
                Text(text = summary, color = AboutColors.OnVariant, style = flex(size = 13, weight = 400, line = 15))
            }
        }
    }
}