@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
package org.apwlabs.krypton.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import org.apwlabs.krypton.R

private fun face(w: Int) = Font(R.font.google_sans_flex, FontWeight(w),
    variationSettings = FontVariation.Settings(FontVariation.weight(w)))
private val GoogleSans = FontFamily(face(400), face(500), face(700))
private fun TextStyle.sans() = copy(fontFamily = GoogleSans)

val AppTypography = Typography().run {
    copy(displaySmall = displaySmall.sans(), headlineMedium = headlineMedium.sans(),
        titleLarge = titleLarge.sans(), titleMedium = titleMedium.sans(), titleSmall = titleSmall.sans(),
        bodyLarge = bodyLarge.sans(), bodyMedium = bodyMedium.sans(), bodySmall = bodySmall.sans(),
        labelLarge = labelLarge.sans())
}