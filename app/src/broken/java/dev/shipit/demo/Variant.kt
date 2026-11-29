package dev.shipit.demo

import android.util.Size
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.common.Barcode

object Variant {
    const val LABEL = "broken"

    const val RECEIVER_FLAGS = ContextCompat.RECEIVER_NOT_EXPORTED
    const val RECEIVER_LABEL = "RECEIVER_NOT_EXPORTED"

    const val REUSE_SCANNER = false
    const val SCANNER_LABEL = "New client per scan"
    val BENCHMARK_INPUT = Size(4032, 3024)

    const val FORMATS_LABEL = "All formats"

    fun scannerOptions(): BarcodeScannerOptions {
        return BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
            .build()
    }

    const val ANALYSIS_LABEL = "Highest available, block producer"
    const val BACKPRESSURE = ImageAnalysis.STRATEGY_BLOCK_PRODUCER

    fun analysisResolution(): ResolutionSelector {
        return ResolutionSelector.Builder()
            .setResolutionStrategy(
                ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY,
            )
            .build()
    }
}
