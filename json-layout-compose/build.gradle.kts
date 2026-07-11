import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.time.LocalDate
import java.io.File
import java.net.URL

val isPublishing = gradle.startParameter.taskNames.any { it.contains("publish", ignoreCase = true) }

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.jetbrainsCompose)
    alias(libs.plugins.serializationPlugin)
    id("module.publication")
    //id("io.github.ttypic.swiftklib") version "0.6.3"
}

kotlin {
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser{
            testTask {
                useKarma{
                    useChrome()
                }
            }
        }
//        binaries.executable()
    }

    js {
        browser()
        binaries.executable()
    }
    jvm()
    androidTarget {
        publishLibraryVariants("release")
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }


    iosX64()
    iosArm64()
    iosSimulatorArm64()
    /*linuxX64()
     */

    sourceSets.all {
        languageSettings.optIn("androidx.compose.animation.ExperimentalAnimationApi")
        languageSettings.optIn("androidx.compose.foundation.ExperimentalFoundationApi")
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.androidx.startup.runtime)
            implementation(libs.androidx.media3.exoplayer.hls)

            implementation(libs.androidx.media3.exoplayer)
            implementation(libs.androidx.media3.ui)
            implementation(libs.androidx.activity.compose)
            //implementation(libs.github.mirzemehdi.google)
            //implementation("com.google.devtools.ksp:symbol-processing-api:2.0.21-1.0.25")
        }
        val commonMain by getting {
            dependencies {
                implementation(compose.components.resources)
                implementation(compose.material3)
                implementation(compose.ui)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.coil.compose) // Check for latest version
                implementation(libs.coil.network.ktor) // For network images
                implementation(libs.ktor.client.core)
                implementation(libs.media.player.kmp)
                //api(libs.kmp.compose.webview)
                //put your multiplatform dependencies here
            }
        }
        val commonTest by getting {
            dependencies {
                implementation(libs.kotlin.test)
                implementation(libs.system.lambda)
            }
        }
        val wasmJsMain by getting {
            dependencies {
                //implementation(libs.ktor.client.core.wasmJs)

                implementation(npm("currency-formatter", "1.5.9"))
            }
        }
        val jsMain by getting {
            dependencies {
                implementation(libs.ktor.client.js)
            }
        }
        val jvmMain by getting {
            dependencies {
                implementation(compose.desktop.common)
                implementation(libs.vlcj)
                //implementation(compose.desktop.currentOs)
                implementation("org.jogamp.jogl:jogl-all:2.6.0")
                implementation("org.jogamp.gluegen:gluegen-rt:2.6.0")
                implementation(libs.compose.multiplatform.media.player)
                implementation(libs.ktor.client.okhttp)
                implementation(libs.ktor.client.java)
                implementation(libs.slf4j.simple)
            }
        }
    }
    /*
    listOf(
        iosX64(),
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach {
        it.compilations {
            val main by getting {
                cinterops {
                    create("HelloSwift")
                    create("Utils")
                }
            }
        }
    }

     */
}

android {
    namespace = "id.dreamfighter.kmp.json.layout.compose"
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

// --- VLC Setup Tasks (replaces ir.mahozad.vlc-setup plugin which conflicts with KMP+AGP) ---
val vlcVersion = "3.0.21"
val vlcDownloadDir = layout.buildDirectory.dir("vlc-download").get().asFile
val vlcMacosDirPath = rootDir.resolve("vlc-libs/macos/vlc").absolutePath
val vlcLinuxDirPath = rootDir.resolve("vlc-libs/linux").absolutePath
val vlcArch = when (System.getProperty("os.arch")) {
    "aarch64" -> "arm64"
    else -> "intel64"
}

val downloadVlcMacos by tasks.registering {
    notCompatibleWithConfigurationCache("downloads external files")
    val dmgFile = File(vlcDownloadDir, "vlc-${vlcVersion}-${vlcArch}.dmg")
    val dmgPath = dmgFile.absolutePath
    val downloadUrl = "https://download.videolan.org/pub/videolan/vlc/${vlcVersion}/macosx/vlc-${vlcVersion}-${vlcArch}.dmg"
    outputs.file(dmgFile)
    doLast {
        val file = File(dmgPath)
        if (!file.exists()) {
            file.parentFile.mkdirs()
            logger.lifecycle("Downloading VLC ${vlcVersion} for macOS (${vlcArch})...")
            URL(downloadUrl).openStream().use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
            logger.lifecycle("Downloaded to $dmgPath")
        } else {
            logger.lifecycle("VLC DMG already exists at $dmgPath")
        }
    }
}

val setupVlcMacos by tasks.registering {
    dependsOn(downloadVlcMacos)
    val dmgPath = File(vlcDownloadDir, "vlc-${vlcVersion}-${vlcArch}.dmg").absolutePath
    val targetDir = vlcMacosDirPath
    val mountPoint = "/tmp/vlc-${vlcVersion}-mount"
    doLast {
        // Mount DMG
        val mountProc = ProcessBuilder("hdiutil", "attach", dmgPath, "-mountpoint", mountPoint)
            .redirectErrorStream(true).start()
        println(mountProc.inputStream.bufferedReader().readText())
        mountProc.waitFor()

        val vlcDir = File(targetDir)
        vlcDir.mkdirs()

        // Copy VLC libraries (libvlc, libvlccore, etc.)
        File("$mountPoint/VLC.app/Contents/MacOS/lib").listFiles()?.forEach { f ->
            f.copyTo(File(vlcDir, f.name), overwrite = true)
        }

        // Copy VLC plugins
        val pluginsDir = File(vlcDir, "plugins")
        pluginsDir.mkdirs()
        File("$mountPoint/VLC.app/Contents/MacOS/plugins").listFiles()?.forEach { f ->
            f.copyTo(File(pluginsDir, f.name), overwrite = true)
        }

        // Unmount DMG
        val detachProc = ProcessBuilder("hdiutil", "detach", mountPoint)
            .redirectErrorStream(true).start()
        println(detachProc.inputStream.bufferedReader().readText())
        detachProc.waitFor()

        logger.lifecycle("VLC files extracted to $targetDir")
    }
}

val vlcSetup by tasks.registering {
    description = "Download and set up VLC native libraries for desktop platforms"
    group = "vlc"
    val osName = System.getProperty("os.name").lowercase()
    when {
        osName.contains("mac") -> dependsOn(setupVlcMacos)
        osName.contains("linux") -> logger.warn("Linux VLC setup: use the original vlc-setup plugin or download manually.")
        osName.contains("win") -> logger.warn("Windows VLC setup: download VLC manually.")
    }
}

compose.desktop {
    application {
        jvmArgs += listOf(
            "-Dprism.verbose=true",
            "-Dprism.order=es2,sw"
        )
        nativeDistributions {
            appResourcesRootDir = rootDir.resolve("vlc-libs/")
        }
    }
}