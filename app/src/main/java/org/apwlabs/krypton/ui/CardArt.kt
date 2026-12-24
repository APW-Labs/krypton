package org.apwlabs.krypton.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.apwlabs.krypton.R
import org.apwlabs.krypton.crypto.CardRules.Brand
import org.apwlabs.krypton.crypto.IdRules
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class Doodle { Swoosh, Circles, Dots, Rings, Arc, Waves, Sun, Hatch }
class CardLook(val colors: List<Color>, val doodle: Doodle)

private val Sealed =
    CardLook(colors = listOf(Color(0xFF454C5E), Color(0xFF2B303D)), doodle = Doodle.Waves)

fun brandLook(brand: Brand?): CardLook = when (brand) {
    null -> Sealed
    Brand.VISA -> CardLook(
        colors = listOf(Color(0xFF1A237E), Color(0xFF283593), Color(0xFF3F51D8)),
        doodle = Doodle.Swoosh
    )

    Brand.MASTERCARD -> CardLook(
        colors = listOf(Color(0xFF1C1C24), Color(0xFF3B1E2A), Color(0xFF5A2A2A)),
        doodle = Doodle.Circles
    )

    Brand.AMEX -> CardLook(
        colors = listOf(Color(0xFF00509E), Color(0xFF0072CE), Color(0xFF3BA3E8)),
        doodle = Doodle.Rings
    )

    Brand.DISCOVER -> CardLook(
        colors = listOf(Color(0xFFB4410B), Color(0xFFE8620F), Color(0xFFF59E0B)),
        doodle = Doodle.Arc
    )

    Brand.RUPAY -> CardLook(
        colors = listOf(Color(0xFF064E3B), Color(0xFF0B7A4B), Color(0xFF16A36A)),
        doodle = Doodle.Dots
    )

    Brand.UNKNOWN -> CardLook(
        colors = listOf(Color(0xFF4A2C82), Color(0xFF6D3FB5), Color(0xFF8E5CE0)),
        doodle = Doodle.Waves
    )
}

fun idLook(type: IdRules.Type?): CardLook = when (type) {
    null -> Sealed
    IdRules.Type.AADHAAR -> CardLook(
        colors = listOf(
            Color(0xFFC2410C), Color(0xFFEA580C), Color(0xFFF59E0B)
        ), doodle = Doodle.Sun
    )

    IdRules.Type.PAN -> CardLook(
        colors = listOf(Color(0xFF1E3A5F), Color(0xFF2A5C8A), Color(0xFF3F83B8)),
        doodle = Doodle.Hatch
    )

    IdRules.Type.LICENCE -> CardLook(
        colors = listOf(
            Color(0xFF065F46), Color(0xFF0F8A6B), Color(0xFF2BB5A0)
        ), doodle = Doodle.Waves
    )

    IdRules.Type.PASSPORT -> CardLook(
        colors = listOf(
            Color(0xFF0B1F4B), Color(0xFF14316F), Color(0xFF1F4A9C)
        ), doodle = Doodle.Rings
    )

    IdRules.Type.VOTER -> CardLook(
        colors = listOf(Color(0xFF5B21B6), Color(0xFF7C3AED), Color(0xFF9F67F5)),
        doodle = Doodle.Dots
    )

    IdRules.Type.OTHER -> CardLook(
        colors = listOf(Color(0xFF334155), Color(0xFF475569), Color(0xFF64748B)),
        doodle = Doodle.Swoosh
    )
}

@Composable
fun CardFrame(
    look: CardLook, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.586f)
            .shadow(elevation = 6.dp, shape)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = look.colors, start = Offset.Zero, end = Offset.Infinite
                )
            )
            .drawBehind {
                doodle(kind = look.doodle)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(size.width * 0.15f, 0f),
                        radius = size.width * 0.8f
                    )
                )
            }, content = content
    )
}

private fun DrawScope.doodle(kind: Doodle) {
    val w = size.width;
    val h = size.height;
    val white = Color.White
    when (kind) {
        Doodle.Swoosh -> repeat(5) { i ->
            val k = i * 0.045f
            val path = Path().apply {
                moveTo(-w * 0.1f, h * (0.9f - k))
                cubicTo(
                    w * 0.3f, h * (0.45f - k), w * 0.6f, h * (1.0f - k), w * 1.1f, h * (0.15f + k)
                )
            }
            drawPath(
                path = path,
                color = white.copy(alpha = 0.05f + i * 0.025f),
                style = Stroke(width = (8 + i * 9).dp.toPx(), cap = StrokeCap.Round)
            )
        }

        Doodle.Circles -> {
            drawCircle(
                Color(0xFFEB001B).copy(alpha = 0.85f), h * 0.17f, Offset(w * 0.74f, h * 0.22f)
            )
            drawCircle(
                Color(0xFFF79E1B).copy(alpha = 0.80f), h * 0.17f, Offset(w * 0.86f, h * 0.22f)
            )
            repeat(4) { i ->
                drawCircle(
                    color = white.copy(alpha = 0.05f),
                    radius = h * (0.25f + i * 0.14f),
                    center = Offset(w * 0.1f, h * 0.9f),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }

        Doodle.Dots -> {
            val step = 14.dp.toPx()
            var y = step / 2
            while (y < h) {
                var x = step / 2
                while (x < w) {
                    drawCircle(
                        color = white.copy(alpha = 0.10f),
                        radius = 1.6f.dp.toPx(),
                        center = Offset(x, y)
                    ); x += step
                }
                y += step
            }
            fun band(offset: Float, color: Color) = drawPath(Path().apply {
                moveTo(w * (0.62f + offset), 0f); lineTo(w * (0.68f + offset), 0f)
                lineTo(w * (0.28f + offset), h); lineTo(w * (0.22f + offset), h); close()
            }, color)
            band(0f, Color(0xFFFF9933).copy(alpha = 0.35f))
            band(0.06f, white.copy(alpha = 0.20f))
            band(0.12f, Color(0xFF8FE3B0).copy(alpha = 0.30f))
        }

        Doodle.Rings -> repeat(14) { i ->
            drawCircle(
                color = white.copy(alpha = 0.16f - i * 0.008f),
                radius = (14 + i * 14).dp.toPx(),
                center = Offset(w * 0.88f, h * 0.18f),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Doodle.Arc -> {
            drawCircle(
                color = white.copy(alpha = 0.14f), radius = h * 0.85f, center = Offset(w, h * 1.05f)
            )
            drawCircle(
                color = white.copy(alpha = 0.10f), radius = h * 0.55f, center = Offset(w, h * 1.05f)
            )
            drawCircle(
                Color(0xFFFFD27A).copy(alpha = 0.25f),
                radius = h * 0.30f,
                center = Offset(w, h * 1.05f)
            )
        }

        Doodle.Waves -> repeat(5) { i ->
            val y = h * (0.25f + i * 0.17f)
            val path = Path().apply {
                moveTo(0f, y)
                cubicTo(w * 0.25f, y - h * 0.12f, w * 0.5f, y + h * 0.12f, w * 0.75f, y - h * 0.05f)
                cubicTo(w * 0.88f, y - h * 0.10f, w * 0.95f, y, w, y - h * 0.04f)
            }
            drawPath(
                path = path,
                color = white.copy(alpha = 0.09f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        Doodle.Sun -> {
            val c = Offset(w * 0.84f, h * 0.24f)
            drawCircle(white.copy(alpha = 0.20f), h * 0.12f, c)
            repeat(24) { i ->
                val a = i * (2 * PI / 24).toFloat()
                val r1 = h * 0.17f;
                val r2 = h * (0.24f + (i % 2) * 0.06f)
                drawLine(
                    color = white.copy(alpha = 0.18f),
                    start = c + Offset(cos(a) * r1, sin(a) * r1),
                    end = c + Offset(cos(a) * r2, sin(a) * r2),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        Doodle.Hatch -> {
            var x = -h
            while (x < w) {
                drawLine(
                    color = white.copy(alpha = 0.07f),
                    start = Offset(x, h),
                    end = Offset(x + h, 0f),
                    strokeWidth = 1.5f.dp.toPx()
                ); x += 18.dp.toPx()
            }
        }
    }
}

@Composable
private fun Chip() = Box(
    modifier = Modifier
        .size(width = 46.dp, height = 34.dp)
        .clip(shape = RoundedCornerShape(size = 7.dp))
        .background(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFF5D98A), Color(0xFFC9A24A)
                )
            )
        )
        .drawBehind {
            val line = Color(0x55000000);
            val s = 1.dp.toPx()
            drawLine(
                color = line,
                start = Offset(0f, size.height / 2),
                Offset(size.width, size.height / 2),
                strokeWidth = s
            )
            drawLine(
                color = line,
                start = Offset(size.width / 3, 0f),
                Offset(size.width / 3, size.height),
                strokeWidth = s
            )
            drawLine(
                color = line,
                start = Offset(size.width * 2 / 3, 0f),
                end = Offset(size.width * 2 / 3, size.height),
                strokeWidth = s
            )
        })

@Composable
private fun Small(text: String) = Text(
    text = text, color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall
)

@Composable
fun PaymentCard(
    brand: Brand?, number: String?, holder: String?, expiry: String?, modifier: Modifier = Modifier
) {
    Crossfade(
        targetState = brand,
        modifier = modifier,
        animationSpec = tween(durationMillis = 600),
        label = "card"
    ) { b ->
        CardFrame(look = brandLook(b)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(all = 24.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = b?.label ?: "Card",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    if (b != null) Spacer(modifier = Modifier.size(1.dp))
                }
                if (b != null) Chip() else Icon(
                    painter = painterResource(id = R.drawable.ic_lock_outline),
                    contentDescription = null,
                    modifier = Modifier.size(width = 20.dp, height = 24.dp),
                    tint = Color.White
                )
                Text(
                    text = number ?: "•••• •••• •••• ••••",
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 20.sp,
                    letterSpacing = 1.sp,
                    maxLines = 1
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Small(text = "CARDHOLDER")
                        Text(text = holder?.ifBlank { "—" } ?: "••••••••",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Small(text = "EXPIRES")
                        Text(
                            text = expiry ?: "••/••",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun IdFace(
    type: IdRules.Type?,
    title: String,
    number: String?,
    name: String?,
    dob: String?,
    modifier: Modifier = Modifier
) {
    Crossfade(
        targetState = type,
        modifier = modifier,
        animationSpec = tween(durationMillis = 600),
        label = "id"
    ) { t ->
        CardFrame(idLook(t)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(all = 24.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = t?.label ?: title,
                    color = Color.White,
                    maxLines = 1,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                val digits = number?.takeIf { it.isNotBlank() }
                Text(
                    text = if (t != null && digits != null) IdRules.format(
                        t, digits
                    ) else "•••• •••• ••••",
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 20.sp,
                    letterSpacing = 1.sp,
                    maxLines = 1
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Small(text = "NAME")
                        Text(text = name?.takeIf { it.isNotBlank() } ?: "••••••••",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Small(text = "BORN")
                        Text(text = dob?.takeIf { it.isNotBlank() } ?: "••/••/••••",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}