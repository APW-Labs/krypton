package org.apwlabs.krypton.scan

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apwlabs.krypton.Pref
import org.apwlabs.krypton.R
import org.apwlabs.krypton.VaultViewModel
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors

@Composable
fun ScanDialog(vm: VaultViewModel, onClose: () -> Unit, onScanned: (ByteArray) -> Unit) {
    val context = LocalContext.current
    fun hasPermission() = ContextCompat.checkSelfPermission(
        context, Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

    var granted by remember { mutableStateOf(hasPermission()) }
    var asked by remember { mutableStateOf(false) }
    var cameraFailed by remember { mutableStateOf(false) }
    val engineOk = remember { Cv.ready }

    var found by remember { mutableStateOf<Overlay?>(null) }
    var capture by remember { mutableStateOf<ImageCapture?>(null) }
    var busy by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    var captured by remember { mutableStateOf<Bitmap?>(null) }
    var shown by remember { mutableStateOf<Bitmap?>(null) }
    var filter by remember {
        mutableStateOf(
            Filter.entries[vm.settings[Pref.ScanFilter].coerceIn(
                0, 2
            )]
        )
    }

    val main = remember { ContextCompat.getMainExecutor(context) }
    val worker = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) { onDispose { worker.shutdown() } }
    val detector = remember { DocumentDetector { result -> main.execute { found = result } } }

    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        vm.cancelExpectLeave()
        granted = ok; asked = true
    }
    LaunchedEffect(Unit) {
        if (!granted) {
            vm.expectLeave(); ask.launch(Manifest.permission.CAMERA)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { granted = hasPermission() }

    fun shoot() {
        val camera = capture ?: return
        if (busy || captured != null) return
        busy = true; problem = null
        val quad = found?.quad ?: Quad(Pt(0.0, 0.0), Pt(1.0, 0.0), Pt(1.0, 1.0), Pt(0.0, 1.0))
        camera.takePicture(worker, object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                var result: Bitmap? = null
                try {
                    val buffer = image.planes[0].buffer
                    val jpeg = ByteArray(buffer.remaining()).also { buffer.get(it) }
                    result = try {
                        Straighten.run(jpeg, image.imageInfo.rotationDegrees, quad)
                    } finally {
                        jpeg.fill(0)
                    }
                } catch (e: Throwable) {
                    result = null
                } finally {
                    image.close()
                }
                main.execute {
                    busy = false
                    if (result == null) problem = "That scan didn't work. Try again." else {
                        captured = result; found = null
                    }
                }
            }

            override fun onError(exception: ImageCaptureException) {
                main.execute { busy = false; problem = "The photo couldn't be taken." }
            }
        })
    }

    val shootNow by rememberUpdatedState { shoot() }
    val auto = vm.settings.flag(Pref.ScanAuto)
    LaunchedEffect(found?.ready) { if (auto && found?.ready == true) shootNow() }
    LaunchedEffect(captured, filter) {
        val source = captured
        shown = if (source == null) null else withContext(Dispatchers.Default) {
            Filters.apply(
                source, filter
            )
        }
    }

    Dialog(
        onDismissRequest = onClose, properties = DialogProperties(
            usePlatformDefaultWidth = false, securePolicy = SecureFlagPolicy.SecureOn
        )
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    !engineOk -> Message(
                        text = "The scanner engine couldn't start.",
                        action = "Close",
                        onAction = onClose
                    )

                    captured != null -> Review(
                        bitmap = shown ?: captured!!,
                        filter = filter,
                        onFilter = { filter = it },
                        onRetake = {
                            captured = null; shown = null; found = null; detector.reset()
                        },
                        onSave = {
                            val out = ByteArrayOutputStream()
                            (shown ?: captured)?.compress(Bitmap.CompressFormat.JPEG, 90, out)
                            onScanned(out.toByteArray())
                        })

                    granted && !cameraFailed -> {
                        CameraPreview(
                            owner = LocalLifecycleOwner.current,
                            analyzer = detector,
                            onBound = { capture = it }) { cameraFailed = true }
                        DetectionOverlay(overlay = found, modifier = Modifier.fillMaxSize())
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val o = found
                            Text(
                                text = problem ?: when {
                                    busy -> "Processing…"
                                    o == null -> "Place the document on a plain, dark surface"
                                    o.ready && auto -> "Got it"
                                    else -> "Hold steady…"
                                }, color = Color.White, textAlign = TextAlign.Center
                            )
                            if (o != null) LinearProgressIndicator(
                                progress = { o.progress }, modifier = Modifier.width(160.dp)
                            )
                            FloatingActionButton(
                                onClick = { shootNow() },
                                modifier = Modifier.size(72.dp),
                                shape = CircleShape,
                                containerColor = Color.White
                            ) {
                                if (busy) CircularProgressIndicator(
                                    modifier = Modifier.size(32.dp), Color.Black
                                )
                                else Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .border(
                                            width = 3.dp, color = Color.Black, shape = CircleShape
                                        )
                                )
                            }
                        }
                    }

                    cameraFailed -> Message(
                        text = "The camera couldn't be started.",
                        action = "Close",
                        onAction = onClose
                    )

                    asked -> Message(
                        text = "Camera access is needed to scan documents. The photo never leaves the app.",
                        action = "Open settings"
                    ) {
                        vm.expectLeave()
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            )
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(8.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = "Close",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun Review(
    bitmap: Bitmap,
    filter: Filter,
    onFilter: (Filter) -> Unit,
    onRetake: () -> Unit,
    onSave: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp),
            contentScale = ContentScale.Fit
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(all = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Filter.entries.forEach {
                        FilterChip(
                            selected = filter == it,
                            onClick = { onFilter(it) },
                            label = { Text(it.label) })
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRetake, modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                    ) { Text("Retake") }
                    Button(
                        onClick = onSave, modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                    ) { Text("Save") }
                }
            }
        }
    }
}

@Composable
private fun Message(text: String, action: String, onAction: () -> Unit) = Column(
    modifier = Modifier
        .fillMaxSize()
        .padding(all = 32.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally
) {
    Text(text = text, color = Color.White, textAlign = TextAlign.Center)
    Spacer(modifier = Modifier.height(16.dp))
    FilledTonalButton(onClick = onAction) { Text(action) }
}

@Composable
private fun CameraPreview(
    owner: LifecycleOwner,
    analyzer: ImageAnalysis.Analyzer,
    onBound: (ImageCapture) -> Unit,
    onError: () -> Unit
) {
    val context = LocalContext.current
    val view = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FIT_CENTER
        }
    }
    val executor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(owner) {
        var disposed = false
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            if (disposed) return@addListener
            try {
                val provider = future.get()
                val ratio = AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
                fun selector(size: Size) =
                    ResolutionSelector.Builder().setAspectRatioStrategy(ratio)
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                size, ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                            )
                        ).build()

                val preview = Preview.Builder().setResolutionSelector(
                    ResolutionSelector.Builder().setAspectRatioStrategy(ratio).build()
                ).build().also { it.surfaceProvider = view.surfaceProvider }
                val analysis =
                    ImageAnalysis.Builder().setResolutionSelector(selector(Size(640, 480)))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888).build()
                        .also { it.setAnalyzer(executor, analyzer) }
                val still = ImageCapture.Builder().setResolutionSelector(selector(Size(2560, 1920)))
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY).build()
                provider.unbindAll()
                provider.bindToLifecycle(
                    owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis, still
                )
                onBound(still)
            } catch (e: Exception) {
                onError()
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            disposed = true
            if (future.isDone) runCatching { future.get().unbindAll() }
            executor.shutdown()
        }
    }
    AndroidView({ view }, Modifier.fillMaxSize())
}

@Composable
private fun DetectionOverlay(overlay: Overlay?, modifier: Modifier) {
    val steady = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        val o = overlay ?: return@Canvas
        val (w, h) = if (size.width / size.height > o.aspect) (size.height * o.aspect) to size.height
        else size.width to (size.width / o.aspect)
        val left = (size.width - w) / 2;
        val top = (size.height - h) / 2
        val pts =
            o.quad.points.map { Offset(left + (it.x * w).toFloat(), top + (it.y * h).toFloat()) }
        val path = Path().apply {
            moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) }; close()
        }
        val color = lerp(Color.White, steady, o.progress)
        drawPath(path, color.copy(alpha = 0.18f))
        drawPath(path, color, style = Stroke(3.dp.toPx(), join = StrokeJoin.Round))
        pts.forEach { drawCircle(color, 7.dp.toPx(), it) }
    }
}