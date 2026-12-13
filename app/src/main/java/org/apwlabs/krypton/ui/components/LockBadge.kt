@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.apwlabs.krypton.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import org.apwlabs.krypton.R

@Composable
fun LockBadge(size: Dp, turn: Float = 0f) = Box(Modifier.size(size), Alignment.Center) {
    Box(Modifier
        .fillMaxSize()
        .graphicsLayer { rotationZ = turn }
        .background(
            MaterialTheme.colorScheme.primaryContainer, MaterialShapes.Cookie9Sided.toShape()
        ))
    Icon(
        painterResource(R.drawable.ic_lock),
        null,
        Modifier.size(size * .4f),
        MaterialTheme.colorScheme.onPrimaryContainer
    )
}