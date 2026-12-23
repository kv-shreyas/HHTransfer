package com.accord.hhtransfer.ui.smartnav.generation

import com.accord.hhtransfer.domain.model.MapTool
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.gen_tool_install_gdal
import com.accord.hhtransfer.resources.gen_tool_install_graphhopper
import com.accord.hhtransfer.resources.gen_tool_install_java
import com.accord.hhtransfer.resources.gen_tool_install_map_writer
import com.accord.hhtransfer.resources.gen_tool_install_osmium
import com.accord.hhtransfer.resources.gen_tool_install_osmosis
import com.accord.hhtransfer.resources.gen_tool_install_poi_writer
import com.accord.hhtransfer.resources.gen_tool_purpose_gdal
import com.accord.hhtransfer.resources.gen_tool_purpose_graphhopper
import com.accord.hhtransfer.resources.gen_tool_purpose_java
import com.accord.hhtransfer.resources.gen_tool_purpose_map_writer
import com.accord.hhtransfer.resources.gen_tool_purpose_osmium
import com.accord.hhtransfer.resources.gen_tool_purpose_osmosis
import com.accord.hhtransfer.resources.gen_tool_purpose_poi_writer
import org.jetbrains.compose.resources.StringResource

/** What each tool is for, as the Tools tab says it. */
internal val MapTool.purpose: StringResource
    get() = when (this) {
        MapTool.Java -> Res.string.gen_tool_purpose_java
        MapTool.Osmosis -> Res.string.gen_tool_purpose_osmosis
        MapTool.MapWriter -> Res.string.gen_tool_purpose_map_writer
        MapTool.PoiWriter -> Res.string.gen_tool_purpose_poi_writer
        MapTool.Osmium -> Res.string.gen_tool_purpose_osmium
        MapTool.Gdal -> Res.string.gen_tool_purpose_gdal
        MapTool.GraphHopper -> Res.string.gen_tool_purpose_graphhopper
    }

/** Where to get each tool and how to install it. */
internal val MapTool.install: StringResource
    get() = when (this) {
        MapTool.Java -> Res.string.gen_tool_install_java
        MapTool.Osmosis -> Res.string.gen_tool_install_osmosis
        MapTool.MapWriter -> Res.string.gen_tool_install_map_writer
        MapTool.PoiWriter -> Res.string.gen_tool_install_poi_writer
        MapTool.Osmium -> Res.string.gen_tool_install_osmium
        MapTool.Gdal -> Res.string.gen_tool_install_gdal
        MapTool.GraphHopper -> Res.string.gen_tool_install_graphhopper
    }
