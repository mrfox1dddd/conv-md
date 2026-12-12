import org.jetbrains.compose.desktop.application.dsl.TargetFormat

val appVersion = "1.0.0"

plugins {
    kotlin("multiplatform"); kotlin("plugin.compose")
    id("org.jetbrains.compose"); id("com.android.application")
}
kotlin {
    androidTarget()
    jvm("desktop")

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime); implementation(compose.foundation); implementation(compose.material3)
            implementation(compose.materialIconsExtended)
            implementation(compose.components.resources)
            implementation("io.github.vinceglb:filekit-dialogs:0.10.0")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.1")
        }
        androidMain.dependencies {
            implementation("androidx.activity:activity-compose:1.10.1")
            implementation("androidx.exifinterface:exifinterface:1.3.7")
            implementation("com.caverock:androidsvg-aar:1.4")
            implementation("io.github.jamaismagic.ffmpeg:ffmpeg-kit-main-full-16kb:6.1.4")
        }
        val desktopMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation("org.apache.xmlgraphics:batik-codec:1.20")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.1")
            }
        }
    }
}
android {
    namespace = "pw.shitcode.convmd"; compileSdk = 35
    defaultConfig { applicationId = "pw.shitcode.convmd"; minSdk = 26; targetSdk = 35; versionCode = 1; versionName = appVersion }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }

    val keystorePath = System.getenv("ANDROID_KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
    if (keystorePath != null) {
        val keystoreFile = File(keystorePath).let { if (it.isAbsolute) it else rootProject.file(keystorePath) }
        signingConfigs {
            create("release") {
                storeFile = keystoreFile
                storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ANDROID_KEY_ALIAS")
                keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
            }
        }
        buildTypes { getByName("release") { signingConfig = signingConfigs.getByName("release") } }
    }
}
compose.resources { packageOfResClass = "pw.shitcode.convmd.res" }

fun File.hasJpackage() = File(this, "bin/jpackage").exists() || File(this, "bin/jpackage.exe").exists()

fun findJdkWithJpackage(): String? {
    val os = System.getProperty("os.name").lowercase()
    val roots = buildList {
        providers.gradleProperty("composeJavaHome").orNull?.let { add(it) }
        providers.environmentVariable("JAVA_HOME").orNull?.let { add(it) }
        System.getProperty("java.home")?.let { add(it) }
        when {
            os.contains("win") -> listOf(
                "C:/Program Files/Java",
                "C:/Program Files/Eclipse Adoptium",
                "C:/Program Files/Microsoft",
            )
            os.contains("mac") -> listOf("/Library/Java/JavaVirtualMachines")
            else -> listOf("/usr/lib/jvm", "/usr/java", "/opt/java", "/opt/jdk")
        }.forEach { base ->
            File(base).listFiles()?.forEach { entry ->
                add(if (os.contains("mac") && File(entry, "Contents/Home").exists()) entry.resolve("Contents/Home").path else entry.path)
            }
        }
    }
    return roots.map(::File).firstOrNull { it.hasJpackage() }?.absolutePath
}

val jdkWithJpackage: String = findJdkWithJpackage() ?: System.getProperty("java.home")

compose.desktop {
    application {
        mainClass = "pw.shitcode.convmd.MainKt"
        javaHome = jdkWithJpackage
        nativeDistributions {
            modules("jdk.security.auth")

            val currentOs = System.getProperty("os.name").lowercase()
            targetFormats(
                *when {
                    currentOs.contains("mac") -> arrayOf(TargetFormat.Dmg, TargetFormat.Pkg)
                    currentOs.contains("win") -> arrayOf(TargetFormat.Msi, TargetFormat.Exe)
                    else -> arrayOf(TargetFormat.Deb, TargetFormat.Rpm, TargetFormat.AppImage)
                },
            )
            packageName = "convmd"
            packageVersion = appVersion
            description = "conv.md — document & media converter"
            vendor = "shitcode"
            copyright = "© 2026 shitcode"
            linux { iconFile.set(project.file("icons/convmd.png")) }
            windows { iconFile.set(project.file("icons/convmd.ico")) }
            macOS { iconFile.set(project.file("icons/convmd.icns")) }
        }
    }
}
