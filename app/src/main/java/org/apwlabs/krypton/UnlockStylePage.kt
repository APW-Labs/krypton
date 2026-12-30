package org.apwlabs.krypton

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.apwlabs.krypton.access.PicturePad
import org.apwlabs.krypton.access.PicturePoints
import org.apwlabs.krypton.access.decodePicture
import java.io.ByteArrayOutputStream

@Composable
fun UnlockStylePage(vm: VaultViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var notice by remember { mutableStateOf<String?>(null) }
    var coding by remember { mutableStateOf(false) }
    var picture by remember { mutableStateOf<ByteArray?>(null) }
    var firstPoints by remember { mutableStateOf<List<Offset>?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        vm.cancelExpectLeave()
        if (uri != null) scope.launch {
            val jpeg = withContext(Dispatchers.IO) {
                squareJpeg(uri) { context.contentResolver.openInputStream(it) }
            }
            if (jpeg == null) notice = "Couldn't read that picture" else {
                firstPoints = null
                picture = jpeg
            }
        }
    }

    fun select(style: UnlockStyle) = vm.requireAuth(always = true) {
        when (style) {
            UnlockStyle.Standard -> vm.chooseStandard()
            UnlockStyle.Calculator -> coding = true
            UnlockStyle.Picture -> {
                vm.expectLeave()
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        }
    }

    SubPage(vm, "Unlock style") {
        Header(text = "Choose one")
        Group {
            UnlockStyle.entries.forEach { style ->
                OptionRow(
                    icon = when (style) {
                        UnlockStyle.Standard -> R.drawable.ic_key
                        UnlockStyle.Calculator -> R.drawable.ic_grid
                        UnlockStyle.Picture -> R.drawable.ic_eye
                    },
                    title = style.label,
                    summary = style.summary,
                    selected = vm.unlockStyle == style,
                    onClick = { select(style) }
                )
            }
        }
        Header(text = "How it works")
        Text(
            when (vm.unlockStyle) {
                UnlockStyle.Standard -> "Unlock with your master password. Fingerprint can be turned on in Settings."
                UnlockStyle.Calculator -> "Type your code and press =. Hold = for the master password. Tap Calculator again to change the code."
                UnlockStyle.Picture -> "Tap Use picture password on the unlock screen. Your master password still works. Tap Picture password again to change it."
            }
        )
    }

    if (coding) {
        DigitsDialog(
            title = "Calculator code",
            help = "6 to 12 digits. It opens your vault, so it is weaker than your master password. It is removed after 10 wrong tries. The app may close when its icon changes.",
            range = 6..12,
            secret = true,
            onSave = { code ->
                vm.chooseCalculator(code) { if (!it) notice = "Couldn't save the code" }
            },
            onClose = { coding = false }
        )
    }

    picture?.let { jpeg ->
        val bitmap = remember(jpeg) { decodePicture(jpeg) } ?: return@let
        val first = firstPoints
        PicturePad(
            bitmap = bitmap,
            title = if (first == null) "Choose 4 points in order" else "Tap the same points again",
            onDismiss = { picture = null }
        ) { points ->
            if (first == null) {
                firstPoints = points
            } else {
                val offsets = PicturePoints.offsets(first)
                val expected = PicturePoints.secret(first, offsets)
                val actual = PicturePoints.secret(points, offsets)
                picture = null
                if (expected.contentEquals(actual)) {
                    vm.choosePicture(expected, offsets, jpeg) {
                        notice = if (it) "Picture password saved" else "Couldn't save the picture password"
                    }
                } else notice = "The points didn't match. Try again."
            }
        }
    }

    notice?.let { Notice(it) { notice = null } }
}

@Composable
internal fun DigitsDialog(
    title: String,
    help: String,
    range: IntRange,
    secret: Boolean,
    onSave: (String) -> Unit,
    onClose: () -> Unit
) {
    var value by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(help)
                OutlinedTextField(
                    value = value,
                    onValueChange = { new -> value = new.filter { it in '0'..'9' }.take(range.last) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = if (secret) PasswordVisualTransformation()
                    else VisualTransformation.None
                )
            }
        },
        confirmButton = {
            TextButton(enabled = value.length in range, onClick = { onSave(value); onClose() }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onClose) { Text("Cancel") }
        }
    )
}

private fun squareJpeg(uri: Uri, open: (Uri) -> java.io.InputStream?): ByteArray? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    open(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (minOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1080) sample *= 2
    val source = open(uri)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
    } ?: return@runCatching null
    val degrees = open(uri)?.use {
        when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) {
            6 -> 90f; 3 -> 180f; 8 -> 270f; else -> 0f
        }
    } ?: 0f
    val side = minOf(source.width, source.height)
    val scale = 1080f / side
    val square = Bitmap.createBitmap(1080, 1080, Bitmap.Config.ARGB_8888)
    val matrix = Matrix().apply {
        postTranslate(-source.width / 2f, -source.height / 2f)
        postRotate(degrees)
        postScale(scale, scale)
        postTranslate(540f, 540f)
    }
    Canvas(square).drawBitmap(source, matrix, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
    ByteArrayOutputStream().also { square.compress(Bitmap.CompressFormat.JPEG, 85, it) }.toByteArray()
}.getOrNull()
