@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.apwlabs.krypton

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.apwlabs.krypton.data.Item
import org.apwlabs.krypton.data.Kind
import org.apwlabs.krypton.ui.theme.colors

internal val Kind.icon
    get() = when (this) {
        Kind.Link -> R.drawable.ic_link
        Kind.Password -> R.drawable.ic_key
        Kind.Card -> R.drawable.ic_card
        Kind.Document -> R.drawable.ic_document
        Kind.Identity -> R.drawable.ic_id
    }
internal val privateKeyboard =
    KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password)
internal val numberKeyboard =
    KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.NumberPassword)

@Composable
internal fun Header(text: String, modifier: Modifier = Modifier) = Text(
    text,
    modifier.padding(start = 16.dp, top = 20.dp, bottom = 8.dp),
    MaterialTheme.colorScheme.primary,
    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
)

@Composable
internal fun Group(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.clip(RoundedCornerShape(28.dp)), Arrangement.spacedBy(2.dp), content = content)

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

/** A rounded-square icon holder, as in the rows of Pixel Settings. */
@Composable
internal fun Badge(icon: Int, container: Color, content: Color, size: Dp = 48.dp) = Box(
    Modifier
        .size(size)
        .background(container, RoundedCornerShape(size * 0.33f)), Alignment.Center
) {
    Icon(painterResource(icon), null, Modifier.size(size * 0.5f), content)
}

@Composable
internal fun Chevron(tint: Color = MaterialTheme.colorScheme.onSurfaceVariant) = Icon(
    painterResource(R.drawable.ic_back), null, Modifier
        .size(18.dp)
        .rotate(180f), tint
)

@Composable
internal fun TabHeader(title: String, subtitle: String) = Column(
    Modifier
        .fillMaxWidth()
        .padding(start = 8.dp, top = 24.dp, bottom = 8.dp)
) {
    Text(
        title,
        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold)
    )
    Text(
        subtitle,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
internal fun SearchField(state: TextFieldState) {
    val c = MaterialTheme.colorScheme
    TextField(
        state,
        Modifier.fillMaxWidth(),
        placeholder = { Text("Search your vault") },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), null) },
        keyboardOptions = privateKeyboard,
        lineLimits = TextFieldLineLimits.SingleLine,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = c.surfaceContainerHigh,
            unfocusedContainerColor = c.surfaceContainerHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        )
    )
}

@Composable
internal fun StarButton(on: Boolean, onClick: () -> Unit) = IconButton(onClick) {
    Icon(
        painterResource(if (on) R.drawable.ic_star_filled else R.drawable.ic_star),
        if (on) "Remove from favourites" else "Add to favourites",
        tint = if (on) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
internal fun ItemRow(vm: VaultViewModel, item: Item, star: Boolean) {
    val (container, content) = item.kind.colors()
    val age = if (System.currentTimeMillis() - item.updated < 60_000) "just now"
    else DateUtils.getRelativeTimeSpanString(
        item.updated, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS
    ).toString().replaceFirstChar { it.lowercase() }
    Entry(
        item.title,
        listOfNotNull(item.kind.label, age, item.tags.ifBlank { null }).joinToString(" · "),
        leading = { Badge(item.kind.icon, container, content) },
        trailing = { if (star) StarButton(item.fav) { vm.toggleFavourite(item) } else Chevron() },
        onClick = {
            vm.page = when (item.kind) {
                Kind.Password -> Page.Password(item)
                Kind.Link -> Page.Link(item)
                Kind.Card -> Page.Card(item)
                Kind.Document -> Page.Document(item)
                Kind.Identity -> Page.Id(item)
            }
        })
}

@Composable
internal fun EmptyNote(text: String) = Text(
    text,
    Modifier
        .fillMaxWidth()
        .padding(24.dp),
    MaterialTheme.colorScheme.onSurfaceVariant,
    style = MaterialTheme.typography.bodyLarge
)