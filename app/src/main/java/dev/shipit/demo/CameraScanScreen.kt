package dev.shipit.demo

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageAnalysis
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanning

@Composable
fun CameraScanScreen() {
    val context = LocalContext.current
    val permission = Manifest.permission.CAMERA
    var granted by remember {
        val status = ContextCompat.checkSelfPermission(
            context,
            permission,
        )
        mutableStateOf(status == PackageManager.PERMISSION_GRANTED)
    }
    var startNanos by remember { mutableStateOf<Long?>(null) }
    var resultMs by remember { mutableStateOf<Double?>(null) }
    var value by remember { mutableStateOf("") }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        granted = isGranted
        startNanos = SystemClock.elapsedRealtimeNanos()
    }

    Label("ML Kit live camera scan")
    Label("Analysis: ${Variant.ANALYSIS_LABEL}")
    Label("Formats: ${Variant.FORMATS_LABEL}")

    BigButton("Start camera scan") {
        resultMs = null
        value = ""
        startNanos = SystemClock.elapsedRealtimeNanos()
        if (!granted) {
            launcher.launch(permission)
        }
    }

    val start = startNanos
    if (start != null && granted) {
        CameraPreview { rawValue ->
            if (resultMs == null) {
                val now = SystemClock.elapsedRealtimeNanos()
                resultMs = (now - start) / 1_000_000.0
                value = rawValue
            }
        }
    }
    if (start != null && !granted) {
        Label("Camera permission needed", Bad)
    }
    resultMs?.let { ms ->
        Label("Tap to first decode")
        Value(formatMs(ms), Good)
        Value(value)
        Label("Measured on this device, this run", Muted)
    }
}

@Composable
private fun CameraPreview(onBarcode: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnBarcode by rememberUpdatedState(onBarcode)
    val controller = remember { LifecycleCameraController(context) }

    DisposableEffect(lifecycleOwner) {
        val executor = ContextCompat.getMainExecutor(context)
        val options = Variant.scannerOptions()
        val scanner = BarcodeScanning.getClient(options)
        val analyzer = MlKitAnalyzer(
            listOf(scanner),
            ImageAnalysis.COORDINATE_SYSTEM_ORIGINAL,
            executor,
        ) { result ->
            val barcodes = result?.getValue(scanner).orEmpty()
            val rawValue = barcodes
                .firstNotNullOfOrNull { it.rawValue }
            if (rawValue != null) {
                latestOnBarcode(rawValue)
            }
        }
        controller.setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
        controller.setImageAnalysisResolutionSelector(
            Variant.analysisResolution(),
        )
        controller.setImageAnalysisBackpressureStrategy(
            Variant.BACKPRESSURE,
        )
        controller.setImageAnalysisAnalyzer(executor, analyzer)
        controller.bindToLifecycle(lifecycleOwner)
        onDispose {
            controller.unbind()
            scanner.close()
        }
    }

    AndroidView(
        factory = { viewContext ->
            val preview = PreviewView(viewContext)
            preview.controller = controller
            preview
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(320.dp),
    )
}
