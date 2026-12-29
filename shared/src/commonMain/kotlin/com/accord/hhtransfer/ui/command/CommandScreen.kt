package com.accord.hhtransfer.ui.command

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.command.CommandViewModel
import com.accord.hhtransfer.ui.components.EmptyState
import com.accord.hhtransfer.ui.components.ScreenHeader
import com.accord.hhtransfer.ui.components.SectionCard
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.presentation.common.asString
import org.jetbrains.compose.resources.stringResource
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.command_client_app_must_have_handler
import com.accord.hhtransfer.resources.command_commands
import com.accord.hhtransfer.resources.command_custom_command
import com.accord.hhtransfer.resources.command_device_id
import com.accord.hhtransfer.resources.command_empty
import com.accord.hhtransfer.resources.command_hex
import com.accord.hhtransfer.resources.command_id_hex
import com.accord.hhtransfer.resources.command_no_device_connected
import com.accord.hhtransfer.resources.command_payload_hex_optional
import com.accord.hhtransfer.resources.command_response
import com.accord.hhtransfer.resources.command_run
import com.accord.hhtransfer.resources.command_select_device_sidebar_choose_connect
import com.accord.hhtransfer.resources.command_send
import com.accord.hhtransfer.resources.command_send_device_id_your_own
import com.accord.hhtransfer.resources.command_tells_client_app_which_id
import com.accord.hhtransfer.resources.command_text

@Composable
fun CommandScreen(viewModel: CommandViewModel, device: UsbDevice?) {
    val state by viewModel.state.collectAsState()
    var deviceId by remember { mutableStateOf("") }
    var commandId by remember { mutableStateOf("") }
    var payload by remember { mutableStateOf("") }

    if (device == null) {
        EmptyState(
            Icons.Outlined.Usb,
            stringResource(Res.string.command_no_device_connected),
            stringResource(Res.string.command_select_device_sidebar_choose_connect),
        )
        return
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp).widthIn(max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ScreenHeader(stringResource(Res.string.command_commands), stringResource(Res.string.command_send_device_id_your_own, device.label))

        CommandCard(stringResource(Res.string.command_device_id), stringResource(Res.string.command_tells_client_app_which_id)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = deviceId,
                    onValueChange = { deviceId = it },
                    label = { Text(stringResource(Res.string.command_device_id)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button({ viewModel.submitDeviceId(device.id, deviceId) }, enabled = !state.isBusy) { Text(stringResource(Res.string.command_send)) }
            }
        }

        CommandCard(stringResource(Res.string.command_custom_command), stringResource(Res.string.command_client_app_must_have_handler)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = commandId,
                    onValueChange = { commandId = it },
                    label = { Text(stringResource(Res.string.command_id_hex)) },
                    placeholder = { Text("10") },
                    singleLine = true,
                    textStyle = CodeTextStyle,
                    modifier = Modifier.width(110.dp),
                )
                OutlinedTextField(
                    value = payload,
                    onValueChange = { payload = it },
                    label = { Text(stringResource(Res.string.command_payload_hex_optional)) },
                    placeholder = { Text("0A 1B") },
                    singleLine = true,
                    textStyle = CodeTextStyle,
                    modifier = Modifier.weight(1f),
                )
                Button({ viewModel.submitCustomCommand(device.id, commandId, payload) }, enabled = !state.isBusy) { Text(stringResource(Res.string.command_run)) }
            }
        }

        if (state.isBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.message?.let { Text(it.asString(), style = MaterialTheme.typography.bodyMedium) }
        state.responseHex?.let { hex ->
            CommandCard(stringResource(Res.string.command_response), null) {
                SelectionContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ResponseValue(stringResource(Res.string.command_hex), hex)
                        ResponseValue(stringResource(Res.string.command_text), state.responseText.orEmpty())
                    }
                }
            }
        }
    }
}

@Composable
private fun CommandCard(title: String, description: String?, content: @Composable () -> Unit) {
    SectionCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                description?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            content()
        }
    }
}

@Composable
private fun ResponseValue(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(value.ifEmpty { stringResource(Res.string.command_empty) }, style = CodeTextStyle, modifier = Modifier.padding(10.dp))
        }
    }
}
