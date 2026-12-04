package nova.lunavane.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import nova.lunavane.AutoTunnelMonitor
import nova.lunavane.AutoTunnelStore
import nova.lunavane.ui.components.SectionCard

@Composable
internal fun AutoTunnelCard() {
    val context = LocalContext.current
    var settings by remember { mutableStateOf(AutoTunnelStore.read(context)) }

    SectionCard(title = "Auto tunnel") {
        AutoTunnelSwitchRow(
            title = "Auto tunnel",
            summary = "Turns the tunnel off on Wi-Fi and back on when you switch to mobile data.",
            checked = settings.enabled,
            enabled = true,
            onCheckedChange = { value ->
                AutoTunnelStore.setEnabled(context, value)
                settings = settings.copy(enabled = value)
                AutoTunnelMonitor.apply(context)
            },
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        AutoTunnelSwitchRow(
            title = "Tunnel on mobile data",
            summary = "If off, the tunnel is not started on mobile data. It is still turned off on Wi-Fi.",
            checked = settings.mobileTunnel,
            enabled = settings.enabled,
            onCheckedChange = { value ->
                AutoTunnelStore.setMobileTunnel(context, value)
                settings = settings.copy(mobileTunnel = value)
                AutoTunnelMonitor.apply(context)
            },
        )
    }
}

@Composable
private fun AutoTunnelSwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}
