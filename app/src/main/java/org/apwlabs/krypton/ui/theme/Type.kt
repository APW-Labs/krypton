@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package org.apwlabs.krypton.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.*
import org.apwlabs.krypton.R

private fun face(w: Int) = Font(
    R.font.atkinson,
    FontWeight(w),
    variationSettings = FontVariation.Settings(FontVariation.weight(w))
)

private val Atkinson = FontFamily(face(400), face(500), face(700))
private val base = Typography()
val Typography = Typography(
    headlineMedium = base.headlineMedium.copy(fontFamily = Atkinson, fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontFamily = Atkinson, fontWeight = FontWeight.Bold),
    bodyLarge = base.bodyLarge.copy(fontFamily = Atkinson),
    bodyMedium = base.bodyMedium.copy(fontFamily = Atkinson),
    labelLarge = base.labelLarge.copy(fontFamily = Atkinson, fontWeight = FontWeight.Bold),
)