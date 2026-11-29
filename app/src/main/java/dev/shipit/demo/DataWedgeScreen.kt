package dev.shipit.demo

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext

private const val LISTEN_WINDOW_MS = 8_000.0

private sealed interface WaitState {
    data object Idle : WaitState

    data class Waiting(
        val startNanos: Long,
        val trigger: String,
    ) : WaitState

    data class Received(
        val elapsedMs: Double?,
        val trigger: String,
        val scan: ScanIntent,
    ) : WaitState

    data class TimedOut(val trigger: String) : WaitState
}

@Composable
fun DataWedgeScreen() {
    val context = LocalContext.current
    val installed = remember { DataWedge.isInstalled(context) }
    var state by remember { mutableStateOf<WaitState>(WaitState.Idle) }
    var elapsedMs by remember { mutableDoubleStateOf(0.0) }

    DisposableEffect(context) {
        val receiver = DataWedge.register(context) { scan ->
            val current = state
            state = if (current is WaitState.Waiting) {
                val ms = msSince(current.startNanos)
                WaitState.Received(ms, current.trigger, scan)
            } else {
                WaitState.Received(null, "none", scan)
            }
        }
        onDispose {
            context.unregisterReceiver(receiver)
        }
    }

    LaunchedEffect(state) {
        val waiting = state as? WaitState.Waiting
            ?: return@LaunchedEffect
        while (state == waiting) {
            withFrameNanos { }
            elapsedMs = msSince(waiting.startNanos)
            if (elapsedMs >= LISTEN_WINDOW_MS) {
                state = WaitState.TimedOut(waiting.trigger)
            }
        }
    }

    Label("DataWedge intent output")
    if (installed) {
        Label("DataWedge: installed", Good)
    } else {
        Label("DataWedge: not on this device", Bad)
    }
    Label("Receiver: ${Variant.RECEIVER_LABEL}")
    Label("Action: ${DataWedge.SCAN_ACTION}", Muted)

    val waiting = state is WaitState.Waiting
    BigButton("Listen for scan", enabled = !waiting) {
        val now = SystemClock.elapsedRealtimeNanos()
        state = WaitState.Waiting(now, "listen")
    }
    BigButton("Soft trigger scan", enabled = installed && !waiting) {
        val now = SystemClock.elapsedRealtimeNanos()
        state = WaitState.Waiting(now, "soft trigger")
        DataWedge.startSoftScan(context)
    }
    BigButton("Set up DataWedge profile", enabled = installed) {
        DataWedge.createProfile(context)
    }

    ShowState(state, elapsedMs)
}

@Composable
private fun ShowState(state: WaitState, elapsedMs: Double) {
    when (state) {
        WaitState.Idle -> {
            Label("Waiting for a tap", Muted)
        }
        is WaitState.Waiting -> {
            Label("Waiting for scan intent…")
            Value(formatMs(elapsedMs))
        }
        is WaitState.Received -> {
            Label("Scan intent received", Good)
            Value(state.scan.data, Good)
            Label("Label type: ${state.scan.labelType}", Muted)
            val ms = state.elapsedMs
            if (ms != null) {
                Label("Since ${state.trigger} tap")
                Value(formatMs(ms))
            }
        }
        is WaitState.TimedOut -> {
            val seconds = (LISTEN_WINDOW_MS / 1000).toInt()
            Label("No scan intent in $seconds s", Bad)
            Value("Timed out", Bad)
        }
    }
}

private fun msSince(startNanos: Long): Double {
    val elapsed = SystemClock.elapsedRealtimeNanos() - startNanos
    return elapsed / 1_000_000.0
}
