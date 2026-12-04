package com.accord.hhtransfer.mapgen

import com.accord.hhtransfer.domain.model.GeoBounds
import java.io.File
import java.sql.DriverManager

/** What a made `.mbtiles` says about itself, from its metadata. */
internal data class MbTilesFacts(val bounds: GeoBounds?, val minZoom: Int, val maxZoom: Int) {
    companion object {
        fun read(file: File): MbTilesFacts? {
            if (!file.isFile) return null
            return DriverManager.getConnection("jdbc:sqlite:${file.path}").use { db ->
                val metadata = db.createStatement().use { statement ->
                    statement.executeQuery("SELECT name, value FROM metadata").use { rows ->
                        buildMap { while (rows.next()) put(rows.getString(1).orEmpty().lowercase(), rows.getString(2).orEmpty()) }
                    }
                }
                val bounds = metadata["bounds"]?.split(',')?.mapNotNull { it.trim().toDoubleOrNull() }?.takeIf { it.size == 4 }
                    ?.let { GeoBounds(south = it[1], west = it[0], north = it[3], east = it[2]) }
                val max = metadata["maxzoom"]?.toIntOrNull() ?: return@use null
                MbTilesFacts(bounds, metadata["minzoom"]?.toIntOrNull() ?: max, max)
            }
        }

        /** Says the map starts at [minZoom], now that the lower levels are there. */
        fun setMinZoom(file: File, minZoom: Int) {
            DriverManager.getConnection("jdbc:sqlite:${file.path}").use { db ->
                db.prepareStatement("DELETE FROM metadata WHERE name = 'minzoom'").use { it.executeUpdate() }
                db.prepareStatement("INSERT INTO metadata (name, value) VALUES ('minzoom', ?)").use { it.setString(1, minZoom.toString()); it.executeUpdate() }
            }
        }
    }
}
