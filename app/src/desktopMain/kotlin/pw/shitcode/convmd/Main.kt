package pw.shitcode.convmd

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import org.jetbrains.compose.resources.painterResource
import pw.shitcode.convmd.res.Res
import pw.shitcode.convmd.res.convmd

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "conv.md",
        icon = painterResource(Res.drawable.convmd),
        state = rememberWindowState(width = 560.dp, height = 820.dp),
    ) { App() }
}
