package dev.shipit.demo

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class BenchmarkResult(
    val firstScanMs: Double,
    val medianMs: Double,
    val warmRuns: Int,
    val values: List<String>,
)

object DecodeBenchmark {
    const val RUNS = 11
    const val CODE_128_VALUE = "SHIPIT-0042"
    const val EAN_13_VALUE = "4006381333931"
    const val FRAME_WIDTH = 4032
    const val FRAME_HEIGHT = 3024

    suspend fun run(
        onProgress: (Int) -> Unit,
    ): BenchmarkResult = withContext(Dispatchers.Default) {
        val frame = renderFrame()
        val shared = if (Variant.REUSE_SCANNER) {
            BarcodeScanning.getClient(Variant.scannerOptions())
        } else {
            null
        }
        val timings = mutableListOf<Double>()
        var values = emptyList<String>()
        for (run in 1..RUNS) {
            val start = SystemClock.elapsedRealtimeNanos()
            values = scanOnce(frame, shared)
            timings += elapsedMs(start)
            onProgress(run)
        }
        shared?.close()
        val warm = timings.drop(1).sorted()
        BenchmarkResult(
            firstScanMs = timings.first(),
            medianMs = warm[warm.size / 2],
            warmRuns = warm.size,
            values = values.sorted(),
        )
    }

    private fun scanOnce(
        frame: Bitmap,
        shared: BarcodeScanner?,
    ): List<String> {
        val input = Variant.BENCHMARK_INPUT
        val scaled = scaleIfNeeded(frame, input.width, input.height)
        val scanner = shared
            ?: BarcodeScanning.getClient(Variant.scannerOptions())
        val image = InputImage.fromBitmap(scaled, 0)
        val barcodes = Tasks.await(scanner.process(image))
        if (shared == null) {
            scanner.close()
        }
        return barcodes.mapNotNull { it.rawValue }
    }

    private fun scaleIfNeeded(
        frame: Bitmap,
        width: Int,
        height: Int,
    ): Bitmap {
        if (frame.width == width) {
            return frame
        }
        return Bitmap.createScaledBitmap(frame, width, height, true)
    }

    private fun elapsedMs(startNanos: Long): Double {
        val elapsed = SystemClock.elapsedRealtimeNanos() - startNanos
        return elapsed / 1_000_000.0
    }

    private fun renderFrame(): Bitmap {
        val frame = Bitmap.createBitmap(
            FRAME_WIDTH,
            FRAME_HEIGHT,
            Bitmap.Config.ARGB_8888,
        )
        val canvas = Canvas(frame)
        canvas.drawColor(Color.rgb(196, 192, 184))
        val box = Paint()
        box.color = Color.rgb(236, 233, 226)
        canvas.drawRect(400f, 600f, 3632f, 2600f, box)
        val code128 = encode(CODE_128_VALUE, BarcodeFormat.CODE_128)
        canvas.drawBitmap(code128, 500f, 800f, null)
        val ean13 = encode(EAN_13_VALUE, BarcodeFormat.EAN_13)
        canvas.drawBitmap(ean13, 1900f, 1800f, null)
        return frame
    }

    private fun encode(value: String, format: BarcodeFormat): Bitmap {
        val writer = MultiFormatWriter()
        val matrix = writer.encode(value, format, 1600, 500)
        val pixels = IntArray(matrix.width * matrix.height)
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                val dark = matrix.get(x, y)
                pixels[y * matrix.width + x] = if (dark) {
                    Color.BLACK
                } else {
                    Color.WHITE
                }
            }
        }
        return Bitmap.createBitmap(
            pixels,
            matrix.width,
            matrix.height,
            Bitmap.Config.ARGB_8888,
        )
    }
}
