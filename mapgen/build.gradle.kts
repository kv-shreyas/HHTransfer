// Map generation: builds Mapsforge .map files and .mbtiles raster maps, and merges them, by running
// outside tools (Osmosis with the Mapsforge plug-ins, osmium, GDAL, GraphHopper) as separate
// processes. Desktop only: those tools don't run on Android. The app talks to it through the
// MapGenerator and MapToolsRepository interfaces in :shared.
plugins {
    alias(libs.plugins.kotlinJvm)
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.kotlinx.coroutinesCore)
    // Reads a made .mbtiles file's metadata, to write SmartNav's .json beside it.
    implementation(libs.sqlite.jdbc)

    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlinx.coroutinesTest)
}
