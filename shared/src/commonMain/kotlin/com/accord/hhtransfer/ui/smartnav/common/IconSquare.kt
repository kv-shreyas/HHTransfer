package com.accord.hhtransfer.ui.smartnav.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/** A grey rounded square with an [icon] in it, [size] dp across, as rows and headers lead with. */
@Composable
internal fun IconSquare(icon: ImageVector, size: Int, description: String? = null) {
    Box(
        Modifier.size(size.dp).background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape((size * 0.3f).dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size((size * 0.48f).dp))
    }
}
