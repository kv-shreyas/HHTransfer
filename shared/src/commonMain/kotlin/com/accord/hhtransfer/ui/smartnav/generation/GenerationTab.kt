package com.accord.hhtransfer.ui.smartnav.generation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.gen_raster_map
import com.accord.hhtransfer.resources.gen_tab_merge
import com.accord.hhtransfer.resources.gen_tab_tools
import com.accord.hhtransfer.resources.gen_vector_map
import org.jetbrains.compose.resources.StringResource

internal enum class GenerationTab(val title: StringResource) {
    Vector(Res.string.gen_vector_map),
    Raster(Res.string.gen_raster_map),
    Merge(Res.string.gen_tab_merge),
    Tools(Res.string.gen_tab_tools),
}
