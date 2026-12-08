import org.jetbrains.compose.desktop.application.dsl.TargetFormat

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


    // The SDK-only JAR, so that this project chooses the Kotlin and coroutines versions.
    implementation(files("libs/secureqt-sdk-jvm-1.0.0.jar"))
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
            packageName = "com.accord.hhtransfer"
            packageVersion = "1.0.0"
            vendor = "Accord"

            // The Accord logo, with light text, on the sidebar's ink with a teal glow.
            linux { iconFile.set(project.file("icons/hhtransfer.png")) }
            windows { iconFile.set(project.file("icons/hhtransfer.ico")) }
            macOS { iconFile.set(project.file("icons/hhtransfer.icns")) }
            includeAllModules = true
            modules("java.sql", "java.instrument", "jdk.unsupported")

            buildTypes.release.proguard {
                isEnabled.set(false)
            }
        }
    }
}