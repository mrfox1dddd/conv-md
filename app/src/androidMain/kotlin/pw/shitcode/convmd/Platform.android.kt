package pw.shitcode.convmd

import java.util.Locale

actual suspend fun ffmpegAvailable(): Boolean = true

actual fun ffmpegInstallHint(): String = ""

actual fun prefersRussian(): Boolean = Locale.getDefault().language == "ru"
