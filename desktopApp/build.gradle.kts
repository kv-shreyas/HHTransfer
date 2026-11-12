import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":shared"))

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

compose.desktop {
    application {
        mainClass = "com.accord.hhtransfer.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Exe, TargetFormat.Deb)
            packageName = "HHTransfer"
            packageVersion = "1.0.0"
            includeAllModules = true
            modules("java.sql", "java.instrument", "jdk.unsupported")

            buildTypes.release.proguard {
                isEnabled.set(false)
            }
        }
    }
}