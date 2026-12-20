package org.apwlabs.krypton.scan

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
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
import org.apwlabs.krypton.R
import org.apwlabs.krypton.VaultViewModel
import java.util.concurrent.Executors

@Composable
fun ScanDialog(vm: VaultViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    fun hasPermission() = ContextCompat.checkSelfPermission(
        context, Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

    var granted by remember { mutableStateOf(hasPermission()) }
    var asked by remember { mutableStateOf(false) }
    var cameraFailed by remember { mutableStateOf(false) }

    val engineOk = remember { Cv.ready }
    var found by remember { mutableStateOf<Overlay?>(null) }
    val mainExecutor = remember { ContextCompat.getMainExecutor(context) }
    val detector =
        remember { DocumentDetector { result -> mainExecutor.execute { found = result } } }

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

                    granted && !cameraFailed -> {
                        CameraPreview(
                            owner = LocalLifecycleOwner.current, analyzer = detector
                        ) { cameraFailed = true }
                        DetectionOverlay(found, Modifier.fillMaxSize())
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
                        painterResource(id = R.drawable.ic_close),
                        contentDescription = "Close",
                        tint = Color.White
                    )
                }
                if (granted && !cameraFailed && engineOk) Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(all = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val o = found
                    Text(
                        text = when {
                            o == null -> "Place the document on a plain, dark surface"; o.ready -> "Got it"; else -> "Hold steady…"
                        }, color = Color.White, textAlign = TextAlign.Center
                    )
                    if (o != null) LinearProgressIndicator({ o.progress }, Modifier.width(160.dp))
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
    Text(text, color = Color.White, textAlign = TextAlign.Center)
    Spacer(Modifier.height(16.dp))
    FilledTonalButton(onClick = onAction) { Text(action) }
}

@Composable
private fun CameraPreview(
    owner: LifecycleOwner, analyzer: ImageAnalysis.Analyzer, onError: () -> Unit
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
                val preview = Preview.Builder().setResolutionSelector(
                        ResolutionSelector.Builder().setAspectRatioStrategy(ratio).build()
                    ).build().also { it.surfaceProvider = view.surfaceProvider }
                val analysis = ImageAnalysis.Builder().setResolutionSelector(
                        ResolutionSelector.Builder().setAspectRatioStrategy(ratio)
                            .setResolutionStrategy(
                                ResolutionStrategy(
                                    Size(640, 480),
                                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                )
                            ).build()
                    ).setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888).build()
                    .also { it.setAnalyzer(executor, analyzer) }
                provider.unbindAll()
                provider.bindToLifecycle(
                    owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis
                )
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
    AndroidView(factory = { view }, Modifier.fillMaxSize())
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
        val color = lerp(start = Color.White, stop = steady, fraction = o.progress)
        drawPath(path, color.copy(alpha = 0.18f))
        drawPath(path, color, style = Stroke(width = 3.dp.toPx(), join = StrokeJoin.Round))
        pts.forEach { drawCircle(color, radius = 7.dp.toPx(), center = it) }
    }
}