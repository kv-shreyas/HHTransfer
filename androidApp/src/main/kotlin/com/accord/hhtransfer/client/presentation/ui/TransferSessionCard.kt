package com.accord.hhtransfer.client.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.client.R
import com.accord.hhtransfer.client.presentation.theme.HHTheme
import com.accord.hhtransfer.client.presentation.ui.components.Card
import com.accord.hhtransfer.client.presentation.ui.components.InfoCallout
import com.accord.hhtransfer.client.presentation.ui.components.InfoRow
import com.accord.hhtransfer.client.presentation.ui.components.Muted
import com.accord.hhtransfer.client.presentation.ui.components.Pill
import com.accord.hhtransfer.client.presentation.ui.components.Tile
import androidx.compose.ui.res.stringResource

@Composable
internal fun SessionCard(hostName: String) {
    Card(Modifier.fillMaxWidth(), padding = PaddingValues(CardInset)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Tile(Icons.Outlined.Computer, HHTheme.colors.transferTile, size = 40.dp)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.session_title), style = MaterialTheme.typography.titleMedium)
                Muted(stringResource(R.string.session_subtitle))
            }
            Pill(stringResource(R.string.session_live), HHTheme.colors.success, dot = true)
        }
        Column(
            Modifier.fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 4.dp),
        ) {
            DetailRow(stringResource(R.string.session_host), hostName)
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
            DetailRow(stringResource(R.string.session_role), stringResource(R.string.session_role_client))
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
            DetailRow(stringResource(R.string.session_transport), stringResource(R.string.session_transport_usb))
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
            DetailRow(stringResource(R.string.session_encryption), stringResource(R.string.session_encryption_value))
        }
        InfoCallout(stringResource(R.string.session_background_hint))
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Box(Modifier.padding(vertical = 10.dp)) { InfoRow(label, value) }
}

@Composable
internal fun EncryptionFooter() {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
        Text(stringResource(R.string.encryption_footer), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A rounded inset box on a card, for paths and other read-only values. */
@Composable
internal fun InsetBox(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 10.dp)) {
        content()
    }
}
