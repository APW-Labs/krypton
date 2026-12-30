@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.apwlabs.krypton

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

@Composable
internal fun SubPage(vm: VaultViewModel, title: String, content: @Composable ColumnScope.() -> Unit) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    Scaffold(Modifier.nestedScroll(scroll.nestedScrollConnection), topBar = {
        LargeTopAppBar(
            title = { Text(title) },
            expandedHeight = 128.dp,
            scrollBehavior = scroll,
            navigationIcon = {
                IconButton(onClick = { vm.page = Page.Home }) {
                    Icon(painterResource(id = R.drawable.ic_back), contentDescription = "Back")
                }
            })
    }) { inner ->
        Column(
            modifier = Modifier
                .padding(paddingValues = inner)
                .verticalScroll(state = rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 32.dp),
            content = content
        )
    }
}

@Composable
internal fun OptionRow(
    icon: Int,
    title: String,
    summary: String,
    selected: Boolean,
    onClick: () -> Unit
) = SettingRow(
    icon = icon,
    title = title,
    summary = summary,
    trailing = { RadioButton(selected = selected, onClick = null) },
    onClick = onClick
)

@Composable
internal fun Notice(text: String, onClose: () -> Unit) = AlertDialog(
    onDismissRequest = onClose,
    text = { Text(text) },
    confirmButton = { TextButton(onClick = onClose) { Text("OK") } }
)
