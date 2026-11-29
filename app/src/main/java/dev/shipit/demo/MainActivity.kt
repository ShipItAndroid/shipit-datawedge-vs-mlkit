package dev.shipit.demo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class Screen {
    Home,
    Benchmark,
    DataWedge,
    Camera,
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(Modifier.fillMaxSize()) {
                    App()
                }
            }
        }
    }
}

@Composable
private fun App() {
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    BackHandler(enabled = screen != Screen.Home) {
        screen = Screen.Home
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        VariantBadge()
        when (screen) {
            Screen.Home -> HomeScreen(onOpen = { screen = it })
            Screen.Benchmark -> BenchmarkScreen()
            Screen.DataWedge -> DataWedgeScreen()
            Screen.Camera -> CameraScanScreen()
        }
    }
}

@Composable
private fun VariantBadge() {
    val color = if (Variant.LABEL == "fixed") {
        Color(0xFF7CE38B)
    } else {
        Color(0xFFFF8A80)
    }
    Text(
        text = "Scan Bench · ${Variant.LABEL} build",
        color = color,
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun HomeScreen(onOpen: (Screen) -> Unit) {
    Label("DataWedge vs ML Kit: which scans faster?")
    BigButton("Decode benchmark") {
        onOpen(Screen.Benchmark)
    }
    BigButton("DataWedge intent") {
        onOpen(Screen.DataWedge)
    }
    BigButton("Camera scan") {
        onOpen(Screen.Camera)
    }
}

@Composable
fun Label(text: String, color: Color = Color.Unspecified) {
    Text(text = text, fontSize = 22.sp, color = color)
}

@Composable
fun Value(text: String, color: Color = Color.Unspecified) {
    Text(
        text = text,
        fontSize = 34.sp,
        fontWeight = FontWeight.Bold,
        color = color,
    )
}

@Composable
fun BigButton(
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            fontSize = 22.sp,
            modifier = Modifier.padding(vertical = 8.dp),
        )
    }
}

val Good = Color(0xFF7CE38B)
val Bad = Color(0xFFFF8A80)
val Muted = Color(0xFFB0B0B0)
