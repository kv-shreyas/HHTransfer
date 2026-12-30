import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.io.ByteArrayOutputStream

// The Android client app (formerly SecureQuickTransfer's :composeApp). It runs on the handheld and
// talks to the desktop host (:desktopApp) over USB through the SecureQT SDK.
plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

val appVersion = file("src/main/kotlin/com/accord/hhtransfer/client/domain/constants/Constants.kt")
    .useLines { lines ->
        lines.firstOrNull { it.contains("PACKAGE_VERSION =") }
            ?.substringAfter("PACKAGE_VERSION =")
            ?.trim()
            ?.removeSurrounding("\"")
    } ?: "0.0.0"

android {
    namespace = "com.accord.hhtransfer.client"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        // The host addresses the client by this id (shared/.../domain/model/AppUpdate.kt); keep them in step.
        applicationId = "com.accord.hhtransfer.client"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 4
        versionName = appVersion
    }
    buildFeatures {
        // BuildConfig.DEBUG: debug builds open the screen when the host connects; release stays in the background.
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = null
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

dependencies {
    // SecureQT SDK, Android flavour, built from source in :secureqt-sdk.
    implementation(project(":secureqt-sdk"))
    implementation(libs.kotlinx.coroutinesCore)

    implementation(libs.compose.runtime)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.materialIconsExtended)
    implementation(libs.compose.ui)
    implementation(libs.compose.uiToolingPreview)
    implementation(libs.androidx.lifecycle.viewmodelCompose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    ksp(libs.androidx.hilt.compiler)

    // The handheld ROM's receiver service classes (from SmartNav_V3's framework jar), for the
    // firmware update. Compile only: the device's framework provides them at run time.
    compileOnly(files("libs/receiver-service-stubs.jar"))
    // android.os.UpdateEngine (a @SystemApi the public SDK leaves out), for OS Update on the Go.
    // Compile only: the device's framework provides the real class. Rebuilt by libs/build-OSUpdateEngine.sh.
    compileOnly(files("libs/OSUpdateEngine.jar"))
    // android.hardware.batterydata (the handheld ROM's battery service, which SmartNav_V3's Battery
    // test reads), taken from SmartNav_V3's framework jar. Compile only: the device's framework provides it.
    compileOnly(files("libs/batterydata-stubs.jar"))
    // android.location.AntennaManager (the handheld ROM's antenna service, which SmartNav_V3's Battery
    // test reads), taken from SmartNav_V3's framework jar. Compile only: the device's framework provides it.
    compileOnly(files("libs/antenna-stubs.jar"))
    // android.hardware.kiosk.KioskManager (the handheld ROM's kiosk service, which SmartNav_V3 uses to keep
    // the device in SmartNav), taken from SmartNav_V3's framework jar. Compile only: the device's framework provides it.
    compileOnly(files("libs/kiosk-stubs.jar"))
    // android.hardware.pressure.PressureManager (the handheld ROM's barometer service, which SmartNav_V3's
    // BIST reads), taken from SmartNav_V3's framework jar. Compile only: the device's framework provides it.
    compileOnly(files("libs/pressure-stubs.jar"))
    // android.hardware.standby.StandbyManager (the handheld ROM's standby service, behind SmartNav_V3's power
    // mode, which its BIST heeds), taken from SmartNav_V3's framework jar. Compile only: the device's framework provides it.
    compileOnly(files("libs/standby-stubs.jar"))

    debugImplementation(libs.compose.uiTooling)

    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlin.testJunit)
}

// =====================================================================
// Platform-key signing / install / run tasks (mirrors Smartnav_V3 setup)
//   ./gradlew :androidApp:signDebugWithPlatformKeys
//   ./gradlew :androidApp:installSignedDebug
//   ./gradlew :androidApp:runSignedDebug
//   (same for Release)
// Uses SQT-APK-Signer/sign_auto.{sh,bat} at the repo root. Tools/platform.pk8 is not in git:
// copy it in from the old SecureQuickTransfer checkout.
// =====================================================================
interface InjectedExecOps {
    @get:javax.inject.Inject
    val execOps: org.gradle.process.ExecOperations
}

afterEvaluate {
    val execOps = objects.newInstance(InjectedExecOps::class.java).execOps
    val isWindows = org.gradle.internal.os.OperatingSystem.current().isWindows
    val signerDir = rootProject.file("SQT-APK-Signer")
    val adbPath = androidComponents.sdkComponents.adb.get().asFile.absolutePath
    val packageName = android.defaultConfig.applicationId!!
    val launchActivity = "$packageName/${android.namespace}.MainActivity"

    fun String.cap(): String = replaceFirstChar { it.uppercase() }

    /**
     * Returns the serial of the first connected device, or null (adb picks the default).
     * Uses execOps rather than `providers.exec`: `providers` is the Project's, and a task action
     * that captures the Project can't be stored in the configuration cache.
     */
    fun firstDeviceSerial(): String? = try {
        val out = ByteArrayOutputStream()
        execOps.exec {
            commandLine(adbPath, "devices")
            standardOutput = out
        }
        out.toString().lines()
            .map { it.trim() }
            .filter { it.endsWith("\tdevice") }
            .map { it.substringBefore("\t") }
            .firstOrNull()
    } catch (e: Exception) {
        null
    }

    fun adb(serial: String?, vararg args: String) {
        execOps.exec {
            commandLine(listOf(adbPath) + (if (serial != null) listOf("-s", serial) else emptyList()) + args)
        }
    }

    fun registerPlatformTasks(buildType: String) {
        val variantName = buildType.cap()
        val apkDir = layout.buildDirectory.dir("outputs/apk/$buildType").get().asFile
        // AGP 9 dropped the old variant API that renamed the APK, so the sign task copies the
        // built APK to the HHTransfer release name and signs that copy.
        val releaseApkName = "HHTransfer_v${appVersion}_$buildType.apk"

        val assembleTaskName = "assemble$variantName"
        val signTaskName = "sign${variantName}WithPlatformKeys"
        val installTaskName = "installSigned$variantName"
        val runTaskName = "runSigned$variantName"

        fun findSignedApk(): File? = apkDir.walkTopDown()
            .filter { it.isFile && it.name.endsWith("_platform_signed.apk") }
            .maxByOrNull { it.lastModified() }

        tasks.register(signTaskName) {
            group = "build"
            description = "Signs the $variantName APK with platform keys"
            dependsOn(assembleTaskName)

            doLast {
                if (!apkDir.exists()) {
                    throw GradleException("APK directory not found: ${apkDir.absolutePath}")
                }

                val builtApk = apkDir.listFiles()
                    ?.filter {
                        it.isFile && it.name.endsWith(".apk") && it.name != releaseApkName &&
                            !it.name.contains("_platform_signed") && !it.name.contains("_aligned")
                    }
                    ?.maxByOrNull { it.lastModified() }
                    ?: throw GradleException("Expected APK not found in ${apkDir.absolutePath}")
                val apkFile = File(apkDir, releaseApkName)
                builtApk.copyTo(apkFile, overwrite = true)

                // Clean old signer output folders (<apk>_output/)
                apkDir.listFiles()
                    ?.filter { it.isDirectory && it.name.endsWith("_output") }
                    ?.forEach { it.deleteRecursively() }

                println("📦 Found APK: ${builtApk.name} -> ${apkFile.name}")

                val signScript = File(signerDir, if (isWindows) "sign_auto.bat" else "sign_auto.sh")
                if (!signScript.exists()) {
                    throw GradleException("${signScript.name} not found at ${signScript.absolutePath}")
                }

                println("🔐 Signing APK...")
                execOps.exec {
                    workingDir = signerDir
                    if (isWindows) {
                        commandLine("cmd", "/c", signScript.absolutePath, apkFile.absolutePath)
                    } else {
                        commandLine("bash", signScript.absolutePath, apkFile.absolutePath)
                    }
                }

                // sign_auto writes to <apkDir>/<base>_output/<base>_platform_signed.apk
                val baseName = apkFile.nameWithoutExtension
                val outDir = File(apkDir, "${baseName}_output")
                val signedApk = File(outDir, "${baseName}_platform_signed.apk")
                if (!signedApk.exists()) {
                    throw GradleException("Signed APK not created by script: ${signedApk.absolutePath}")
                }

                // Remove the intermediate aligned APK
                File(outDir, "${baseName}_aligned.apk").delete()

                println("✅ Signed APK: ${signedApk.absolutePath}")
            }
        }

        tasks.register(installTaskName) {
            group = "install"
            description = "Installs signed $variantName APK"
            dependsOn(signTaskName)

            doLast {
                val signedApk = findSignedApk()
                    ?: throw GradleException("Signed APK not found for $variantName")

                println("📲 Installing APK: ${signedApk.name}")
                val serial = firstDeviceSerial()
                // --no-incremental: system (sharedUserId) apps can't be installed incrementally,
                // so skip the doomed first attempt and its misleading error.
                adb(serial, "install", "--no-incremental", "-r", "-t", "-d", "-g", signedApk.absolutePath)
                println("✅ Installed successfully on device: ${serial ?: "default"}")
            }
        }

        tasks.register(runTaskName) {
            group = "install"
            description = "Install + Launch $variantName"
            dependsOn(installTaskName)

            doLast {
                println("🚀 Launching: $launchActivity")
                val serial = firstDeviceSerial()
                adb(serial, "shell", "am", "start", "-n", launchActivity)
                println("✅ App launched on device: ${serial ?: "default"}")
            }
        }
    }

    registerPlatformTasks("debug")
    registerPlatformTasks("release")
}
