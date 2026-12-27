package org.apwlabs.krypton

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import org.apwlabs.krypton.data.Kind

@Composable
fun CategoryPage(vm: VaultViewModel, kind: Kind) {
    val index = vm.index ?: return
    val c = MaterialTheme.colorScheme
    val version = vm.dataVersion
    val items = remember(index, kind, version) { index.search("", kind) }
    Scaffold(topBar = {
        TopAppBar(title = { Text(text = kind.label) }, navigationIcon = {
            IconButton(onClick = { vm.page = Page.Home }) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_back),
                    contentDescription = "Back"
                )
            }
        })
    }, floatingActionButton = {
        ExtendedFloatingActionButton(
            onClick = { vm.page = Page.Add },
            containerColor = c.tertiary,
            contentColor = c.onTertiary,
            icon = {
                Icon(
                    painter = painterResource(id = R.drawable.ic_add), contentDescription = null
                )
            },
            text = { Text("Add item") })
    }) { inner ->
        LazyColumn(
            modifier = Modifier
                .padding(paddingValues = inner)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp)
        ) {
            if (items.isEmpty()) item { EmptyNote(text = "No ${kind.label.lowercase()} yet. Tap Add item to save one.") }
            else item {
                Group {
                    items.forEach {
                        androidx.compose.runtime.key(it.id) {
                            ItemRow(
                                vm = vm, item = it, star = true
                            )
                        }
                    }
                }
            }
        }
    }
}