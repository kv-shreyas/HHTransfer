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

    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlinx.coroutinesTest)
}

compose.desktop {
    application {
        mainClass = "com.accord.hhtransfer.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "com.accord.hhtransfer"
            packageVersion = "1.0.0"
            modules("java.instrument", "jdk.unsupported")
        }
    }
}