package org.apwlabs.krypton

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.apwlabs.krypton.data.Kind
import org.apwlabs.krypton.ui.theme.colors

@Composable
fun VaultTab(vm: VaultViewModel) {
    val index = vm.index ?: return
    val c = MaterialTheme.colorScheme
    var chip by remember { mutableIntStateOf(0) }
    val version = vm.dataVersion
    val counts = remember(index, version) { index.counts() }
    val total = counts.values.sum()
    val favourites = remember(index, version) { index.search("", null, onlyFavourites = true) }
    val recent = remember(index, version) { index.search("", null) }

    fun open(kind: Kind) {
        vm.page = Page.Category(kind)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                TabHeader(
                    title = "Vault",
                    subtitle = if (total == 1) "1 item, encrypted on this phone" else "$total items, encrypted on this phone"
                )
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(state = rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("All", "Favourites", "Recent").forEachIndexed { i, label ->
                        FilterChip(
                            selected = chip == i,
                            onClick = { chip = i },
                            label = { Text(text = label, fontWeight = FontWeight.Bold) },
                            shape = RoundedCornerShape(size = 12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = c.primary, selectedLabelColor = c.onPrimary
                            )
                        )
                    }
                }
            }
            when (chip) {
                0 -> item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BentoTile(
                                kind = Kind.Password, counts = counts, shape = RoundedCornerShape(
                                    topStart = 32.dp,
                                    topEnd = 12.dp,
                                    bottomEnd = 12.dp,
                                    bottomStart = 12.dp
                                ), height = 136.dp, modifier = Modifier.weight(1f)
                            ) { open(Kind.Password) }
                            BentoTile(
                                kind = Kind.Card, counts = counts, shape = RoundedCornerShape(
                                    topStart = 12.dp,
                                    topEnd = 56.dp,
                                    bottomEnd = 12.dp,
                                    bottomStart = 12.dp
                                ), height = 136.dp, modifier = Modifier.weight(1f)
                            ) { open(Kind.Card) }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BentoTile(
                                kind = Kind.Identity, counts = counts, shape = RoundedCornerShape(
                                    topStart = 12.dp,
                                    topEnd = 12.dp,
                                    bottomEnd = 12.dp,
                                    bottomStart = 32.dp
                                ), height = 136.dp, modifier = Modifier.weight(1f)
                            ) { open(Kind.Identity) }
                            BentoTile(
                                kind = Kind.Link, counts = counts, shape = RoundedCornerShape(
                                    topStart = 12.dp,
                                    topEnd = 12.dp,
                                    bottomEnd = 32.dp,
                                    bottomStart = 12.dp
                                ), height = 136.dp, modifier = Modifier.weight(1f)
                            ) { open(Kind.Link) }
                        }
                        BentoTile(
                            kind = Kind.Document, counts = counts, shape = RoundedCornerShape(
                                topStart = 12.dp,
                                topEnd = 12.dp,
                                bottomEnd = 56.dp,
                                bottomStart = 12.dp
                            ), height = 112.dp, modifier = Modifier.fillMaxWidth()
                        ) { open(Kind.Document) }
                    }
                }

                1 -> if (favourites.isEmpty()) item { EmptyNote("Tap the star on an item to keep it here.") }
                else item {
                    Group {
                        favourites.forEach {
                            key(it.id) {
                                ItemRow(
                                    vm = vm, item = it, star = true
                                )
                            }
                        }
                    }
                }

                else -> if (recent.isEmpty()) item { EmptyNote("Nothing here yet.") }
                else item {
                    Group {
                        recent.forEach {
                            key(it.id) {
                                ItemRow(
                                    vm = vm, item = it, star = true
                                )
                            }
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { vm.page = Page.Add },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(all = 16.dp),
            containerColor = c.tertiary,
            contentColor = c.onTertiary,
            icon = {
                Icon(
                    painter = painterResource(id = R.drawable.ic_add), contentDescription = null
                )
            },
            text = { Text(text = "Add item", fontWeight = FontWeight.Bold) }
        )
    }
}

@Composable
private fun BentoTile(
    kind: Kind,
    counts: Map<Kind, Int>,
    shape: Shape,
    height: Dp,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val (container, content) = kind.colors()
    val n = counts[kind] ?: 0
    Surface(
        onClick = onClick,
        modifier = modifier.height(height),
        shape = shape,
        color = container,
        contentColor = content
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(all = 20.dp), verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                painter = painterResource(id = kind.icon),
                contentDescription = null,
                modifier = Modifier.size(32.dp)
            )
            Column {
                Text(
                    text = kind.label,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
                Text(
                    text = if (n == 1) "1 item" else "$n items",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}