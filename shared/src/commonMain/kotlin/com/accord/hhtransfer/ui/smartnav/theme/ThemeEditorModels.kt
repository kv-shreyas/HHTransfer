package com.accord.hhtransfer.ui.smartnav.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.accord.hhtransfer.domain.model.ThemeEdit
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.theme_tab_colours
import com.accord.hhtransfer.resources.theme_tab_features
import com.accord.hhtransfer.resources.theme_tab_labels
import org.jetbrains.compose.resources.StringResource

internal enum class EditorTab(val title: StringResource) {
    Colours(Res.string.theme_tab_colours),
    Labels(Res.string.theme_tab_labels),
    Features(Res.string.theme_tab_features),
}

/** A colour being picked: what the dialog says, and the change a chosen colour makes (null for none). */
internal class ColorRequest(val title: String, val message: String?, val initial: String?, val edit: (String) -> ThemeEdit?)
