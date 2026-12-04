package com.accord.hhtransfer.ui.smartnav.generation

import com.accord.hhtransfer.domain.model.MapTool

/** What each tool is for, as the Tools tab says it. */
internal val MapTool.purpose: String
    get() = when (this) {
        MapTool.Java -> "Runs Osmosis, its map plug-ins and GraphHopper."
        MapTool.Osmosis -> "Reads OpenStreetMap data and writes it out with the plug-ins below."
        MapTool.MapWriter -> "Writes Mapsforge .map files. An Osmosis plug-in, kept in Osmosis's plug-ins folder."
        MapTool.PoiWriter -> "Writes the .sqlite search data of a SmartNav map set (optional). An Osmosis plug-in, kept in Osmosis's plug-ins folder."
        MapTool.Osmium -> "Merges .osm.pbf files and cuts areas out of them, quickly."
        MapTool.Gdal -> "Turns images (GeoTIFF and others) into .mbtiles raster maps."
        MapTool.GraphHopper -> "Builds the -gh routing folder of a SmartNav map set (optional)."
    }

/** Where to get each tool and how to install it. */
internal val MapTool.install: String
    get() = when (this) {
        MapTool.Java -> "Ubuntu: sudo apt install openjdk-21-jre. Windows: the Temurin JRE from adoptium.net."
        MapTool.Osmosis -> "Download the zip from github.com/openstreetmap/osmosis/releases and unzip it. On Linux choose bin/osmosis, the file without an extension; bin\\osmosis.bat is for Windows."
        MapTool.MapWriter -> "From Maven Central, org.mapsforge:mapsforge-map-writer: the file ending jar-with-dependencies.jar (0.21.0 matches the India map you have now). Add jar… copies it to ~/.openstreetmap/osmosis/plugins (on Windows, %APPDATA%\\openstreetmap\\osmosis\\plugins), where Osmosis looks."
        MapTool.PoiWriter -> "From Maven Central, org.mapsforge:mapsforge-poi-writer: the file ending jar-with-dependencies.jar, the same version as the map-writer."
        MapTool.Osmium -> "Ubuntu: sudo apt install osmium-tool. Windows: the OSGeo4W installer, or conda install -c conda-forge osmium-tool."
        MapTool.Gdal -> "Ubuntu: sudo apt install gdal-bin. Windows: the OSGeo4W installer, package gdal. Choose gdal_translate; gdalbuildvrt, gdalwarp and gdaladdo must be beside it."
        MapTool.GraphHopper -> "graphhopper-web-<version>.jar from github.com/graphhopper/graphhopper/releases. It must be the version the SmartNav app uses, or the handhelds can't read the routing data."
    }
