package dev.shipit.demo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun BenchmarkScreen() {
    val scope = rememberCoroutineScope()
    var running by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<BenchmarkResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    Label("ML Kit decode, synthetic camera frame")
    Label("Frame: 4032x3024, Code 128 + EAN-13", Muted)
    val input = Variant.BENCHMARK_INPUT
    Label("Input: ${input.width}x${input.height}")
    Label("Formats: ${Variant.FORMATS_LABEL}")
    Label("Scanner: ${Variant.SCANNER_LABEL}")

    BigButton(
        text = if (running) "Running…" else "Run ML Kit benchmark",
        enabled = !running,
    ) {
        running = true
        result = null
        error = null
        progress = 0
        scope.launch {
            try {
                result = DecodeBenchmark.run { progress = it }
            } catch (e: Exception) {
                error = e.message ?: e.javaClass.simpleName
            } finally {
                running = false
            }
        }
    }

    if (running) {
        Value("Scan $progress of ${DecodeBenchmark.RUNS}")
    }
    error?.let {
        Label("Failed: $it", Bad)
    }
    result?.let { ShowResult(it) }
}

@Composable
private fun ShowResult(result: BenchmarkResult) {
    Label("First scan (includes setup)")
    Value(formatMs(result.firstScanMs))
    Label("Median of next ${result.warmRuns} scans")
    Value(formatMs(result.medianMs), Good)
    val expected = listOf(
        DecodeBenchmark.CODE_128_VALUE,
        DecodeBenchmark.EAN_13_VALUE,
    )
    val found = expected.count { it in result.values }
    val color = if (found == expected.size) Good else Bad
    Label("Decoded $found of ${expected.size} barcodes", color)
    Label("Measured on this device, this run", Muted)
}

fun formatMs(ms: Double): String {
    return String.format(Locale.US, "%.1f ms", ms)
}
