package org.apwlabs.krypton.scan

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

@Composable
fun ScanDialog(vm: VaultViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    fun hasPermission() = ContextCompat.checkSelfPermission(
        context, Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

    var granted by remember { mutableStateOf(hasPermission()) }
    var asked by remember { mutableStateOf(false) }
    var cameraFailed by remember { mutableStateOf(false) }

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
        onClose,
        DialogProperties(usePlatformDefaultWidth = false, securePolicy = SecureFlagPolicy.SecureOn)
    ) {
        Surface(Modifier.fillMaxSize(), color = Color.Black) {
            Box(Modifier.fillMaxSize()) {
                when {
                    granted && !cameraFailed -> CameraPreview(LocalLifecycleOwner.current) {
                        cameraFailed = true
                    }

                    cameraFailed -> Message("The camera couldn't be started.", "Close", onClose)
                    asked -> Message(
                        "Camera access is needed to scan documents. The photo never leaves the app.",
                        "Open settings"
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
                    onClose, Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(8.dp)
                ) {
                    Icon(painterResource(R.drawable.ic_close), "Close", tint = Color.White)
                }
                if (granted && !cameraFailed) Text(
                    "Place the document on a plain, dark surface",
                    Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(24.dp),
                    Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun Message(text: String, action: String, onAction: () -> Unit) = Column(
    Modifier
        .fillMaxSize()
        .padding(32.dp), Arrangement.Center, Alignment.CenterHorizontally
) {
    Text(text, color = Color.White, textAlign = TextAlign.Center)
    Spacer(Modifier.height(16.dp))
    FilledTonalButton(onAction) { Text(action) }
}

@Composable
private fun CameraPreview(owner: LifecycleOwner, onError: () -> Unit) {
    val context = LocalContext.current
    val view = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FIT_CENTER
        }
    }
    DisposableEffect(owner) {
        var disposed = false
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            if (disposed) return@addListener
            try {
                val provider = future.get()
                val preview =
                    Preview.Builder().build().also { it.surfaceProvider = view.surfaceProvider }
                provider.unbindAll()
                provider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview)
            } catch (e: Exception) {
                onError()
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            disposed = true
            if (future.isDone) runCatching { future.get().unbindAll() }
        }
    }
    AndroidView({ view }, Modifier.fillMaxSize())
}