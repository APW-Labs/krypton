@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package org.apwlabs.krypton

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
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

    fun open(kind: Kind) { vm.page = Page.Category(kind) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 112.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { TabHeader("Vault", if (total == 1) "1 item, encrypted on this phone" else "$total items, encrypted on this phone") }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "Favourites", "Recent").forEachIndexed { i, label ->
                        FilterChip(chip == i, { chip = i }, { Text(label, fontWeight = FontWeight.Bold) },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = c.primary, selectedLabelColor = c.onPrimary))
                    }
                }
            }
            when (chip) {
                0 -> item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                            BentoTile(Kind.Password, counts, RoundedCornerShape(32.dp, 12.dp, 12.dp, 12.dp), 136.dp, Modifier.weight(1f)) { open(Kind.Password) }
                            BentoTile(Kind.Card, counts, RoundedCornerShape(12.dp, 56.dp, 12.dp, 12.dp), 136.dp, Modifier.weight(1f)) { open(Kind.Card) }
                        }
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                            BentoTile(Kind.Identity, counts, RoundedCornerShape(12.dp, 12.dp, 12.dp, 32.dp), 136.dp, Modifier.weight(1f)) { open(Kind.Identity) }
                            BentoTile(Kind.Link, counts, RoundedCornerShape(12.dp, 12.dp, 32.dp, 12.dp), 136.dp, Modifier.weight(1f)) { open(Kind.Link) }
                        }
                        BentoTile(Kind.Document, counts, RoundedCornerShape(12.dp, 12.dp, 56.dp, 12.dp), 112.dp, Modifier.fillMaxWidth()) { open(Kind.Document) }
                    }
                }
                1 -> if (favourites.isEmpty()) item { EmptyNote("Tap the star on an item to keep it here.") }
                else item { Group { favourites.forEach { key(it.id) { ItemRow(vm, it, star = true) } } } }
                else -> if (recent.isEmpty()) item { EmptyNote("Nothing here yet.") }
                else item { Group { recent.forEach { key(it.id) { ItemRow(vm, it, star = true) } } } }
            }
        }
        ExtendedFloatingActionButton(
            { vm.page = Page.Add }, Modifier.align(Alignment.BottomEnd).padding(16.dp),
            containerColor = c.tertiary, contentColor = c.onTertiary,
            icon = { Icon(painterResource(R.drawable.ic_add), null) }, text = { Text("Add item", fontWeight = FontWeight.Bold) })
    }
}

@Composable
private fun BentoTile(kind: Kind, counts: Map<Kind, Int>, shape: Shape, height: Dp, modifier: Modifier, onClick: () -> Unit) {
    val (container, content) = kind.colors()
    val n = counts[kind] ?: 0
    Surface(onClick, modifier.height(height), shape = shape, color = container, contentColor = content) {
        Column(Modifier.fillMaxSize().padding(20.dp), Arrangement.SpaceBetween) {
            Icon(painterResource(kind.icon), null, Modifier.size(32.dp))
            Column {
                Text(kind.label, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                Text(if (n == 1) "1 item" else "$n items", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}