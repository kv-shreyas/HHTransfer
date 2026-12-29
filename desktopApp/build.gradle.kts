import org.jetbrains.compose.desktop.application.dsl.TargetFormat

// The app version lives in one place: PACKAGE_VERSION in the Android client's Constants.kt.
// The desktop installers take it from there, so both apps are released with the same number.
val appVersion = rootProject.file("androidApp/src/main/kotlin/com/accord/hhtransfer/client/domain/constants/Constants.kt")
    .useLines { lines ->
        lines.firstOrNull { it.contains("PACKAGE_VERSION =") }
            ?.substringAfter("PACKAGE_VERSION =")
            ?.trim()
            ?.removeSurrounding("\"")
    } ?: error("PACKAGE_VERSION not found in androidApp Constants.kt")

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":shared"))
    implementation(project(":usb-driver-installer"))
    // Map generation: runs Osmosis, osmium, GDAL and GraphHopper to build and merge maps.
    implementation(project(":mapgen"))

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)
    implementation(libs.koin.core)


    // SecureQT SDK, built from source in :secureqt-sdk (it brings usb4java with it).
    implementation(project(":secureqt-sdk"))
    implementation(libs.usb4java)

    // Offline maps: Mapsforge draws vector .map files, and MBTiles raster files are SQLite databases.
    implementation(libs.mapsforge.map.awt)
    implementation(libs.mapsforge.map.reader)
    implementation(libs.mapsforge.themes)
    implementation(libs.sqlite.jdbc)

    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlinx.coroutinesTest)
}

// The Handheld OS Flash Station (a separate Linux x86-64 program, kept in the repository's tools/ folder)
// ships as an app resource rather than inside the jar. Compose copies <root>/linux-x64 into the app's
// resources folder for `run` and for the Linux packages only, and tells the app where that is through
// the compose.application.resources.dir property. FlashStationLauncher looks there first.
val appResourcesDir = layout.buildDirectory.dir("appResources")
val prepareFlashStation = tasks.register<Sync>("prepareFlashStation") {
    from(rootProject.layout.projectDirectory.file("tools/HandheldOSFlashStation-EXE"))
    into(appResourcesDir.map { it.dir("linux-x64") })
    filePermissions { unix("rwxr-xr-x") }
}
tasks.matching { it.name == "prepareAppResources" }.configureEach { dependsOn(prepareFlashStation) }

compose.desktop {
    application {
        mainClass = "com.accord.hhtransfer.MainKt"

        nativeDistributions {
            appResourcesRootDir.set(appResourcesDir)
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Exe, TargetFormat.Deb)
            // The name people see: the app's name in the Start menu, the applications menu, the Dock and
            // the installed apps lists, and its install folder.
            packageName = "HHTransfer"
            packageVersion = appVersion
            description = "HHTransfer"
            vendor = "Accord"

            // The Accord logo, with light text, on the sidebar's ink with a teal glow.
            linux {
                iconFile.set(project.file("icons/hhtransfer.png"))
                // The .deb package keeps its old name, so installing this upgrades an earlier install.
                packageName = "com.accord.hhtransfer"
                menuGroup = "Accord"
                appCategory = "Utility"
                shortcut = true
            }
            windows {
                iconFile.set(project.file("icons/hhtransfer.ico"))
                menuGroup = "Accord"
                shortcut = true
                // Fixed, so every later installer upgrades this one in place. Never change it.
                upgradeUuid = "7d7f8099-59d3-453c-84d7-ecda27f9fde6"
            }
            macOS {
                iconFile.set(project.file("icons/hhtransfer.icns"))
                bundleID = "com.accord.hhtransfer"
            }
            includeAllModules = true
            modules("java.sql", "java.instrument", "jdk.unsupported")

            buildTypes.release.proguard {
                isEnabled.set(false)
            }
        }
    }
}