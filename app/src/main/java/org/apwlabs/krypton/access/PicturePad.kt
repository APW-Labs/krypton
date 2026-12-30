package org.apwlabs.krypton.access

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.nio.ByteBuffer
import kotlin.math.floor

object PicturePoints {
    const val COUNT = 4
    private const val CELL = 0.12f

    fun offsets(points: List<Offset>): ByteArray {
        val out = ByteBuffer.allocate(points.size * 8)
        points.forEach { out.putFloat((it.x - CELL / 2).mod(CELL)).putFloat((it.y - CELL / 2).mod(CELL)) }
        return out.array()
    }

    fun secret(points: List<Offset>, offsets: ByteArray): ByteArray {
        val b = ByteBuffer.wrap(offsets)
        return points.joinToString(";") {
            val x = floor((it.x - b.float) / CELL).toInt()
            val y = floor((it.y - b.float) / CELL).toInt()
            "$x,$y"
        }.toByteArray()
    }
}

fun decodePicture(jpeg: ByteArray): Bitmap? = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)

@Composable
fun PicturePad(
    bitmap: Bitmap,
    title: String,
    onDismiss: () -> Unit,
    onPoints: (List<Offset>) -> Unit
) {
    var points by remember(title) { mutableStateOf(listOf<Offset>()) }
    val image = remember(bitmap) { bitmap.asImageBitmap() }
    val accent = MaterialTheme.colorScheme.primary

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = title, style = MaterialTheme.typography.titleLarge)
                Text(text = "${points.size} of ${PicturePoints.COUNT} points")
                Box(modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth().aspectRatio(1f)) {
                    Image(
                        bitmap = image,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Canvas(
                        modifier = Modifier.fillMaxSize().pointerInput(title) {
                            detectTapGestures { tap ->
                                if (points.size < PicturePoints.COUNT) {
                                    points = points + Offset(tap.x / size.width, tap.y / size.width)
                                    if (points.size == PicturePoints.COUNT) {
                                        val chosen = points
                                        points = emptyList()
                                        onPoints(chosen)
                                    }
                                }
                            }
                        }
                    ) {
                        points.forEach {
                            drawCircle(accent, 10.dp.toPx(), Offset(it.x * size.width, it.y * size.width))
                        }
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    }
}
