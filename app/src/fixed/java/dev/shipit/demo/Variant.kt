package dev.shipit.demo

import android.util.Size
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.common.Barcode

object Variant {
    const val LABEL = "fixed"

    const val RECEIVER_FLAGS = ContextCompat.RECEIVER_EXPORTED
    const val RECEIVER_LABEL = "RECEIVER_EXPORTED"

    const val REUSE_SCANNER = true
    const val SCANNER_LABEL = "One client, reused"
    val BENCHMARK_INPUT = Size(1280, 960)

    const val FORMATS_LABEL = "Code 128 + EAN-13"

    fun scannerOptions(): BarcodeScannerOptions {
        return BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_EAN_13,
            )
            .build()
    }

    const val ANALYSIS_LABEL = "1280x720 target, keep only latest"
    const val BACKPRESSURE = ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST

    fun analysisResolution(): ResolutionSelector {
        val target = ResolutionStrategy(
            Size(1280, 720),
            ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
        )
        return ResolutionSelector.Builder()
            .setResolutionStrategy(target)
            .build()
    }
}
