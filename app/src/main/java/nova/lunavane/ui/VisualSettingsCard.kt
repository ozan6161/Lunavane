package nova.lunavane.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun VisualSettingsCard(modifier: Modifier = Modifier) {
    val prefs = rememberVisualPrefs()
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Görünüm",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )

            SwitchRow(
                title = "Durum renkleri",
                checked = prefs.statusColors,
                onChange = { prefs.updateStatusColors(it) },
            )
            ChipRow(
                label = "Bağlıyken renk",
                options = listOf(
                    StatusPaletteMode.GREEN to "Yeşil",
                    StatusPaletteMode.BLUE to "Mavi",
                    StatusPaletteMode.PURPLE to "Mor",
                ),
                selected = prefs.palette,
                enabled = prefs.statusColors,
                onSelect = { prefs.updatePalette(it) },
            )

            SwitchRow(
                title = "Nefes efekti",
                checked = prefs.breathing,
                onChange = { prefs.updateBreathing(it) },
            )
            ChipRow(
                label = "Nefes hızı",
                options = listOf(
                    BreathingSpeed.SLOW to "Yavaş",
                    BreathingSpeed.NORMAL to "Normal",
                    BreathingSpeed.FAST to "Hızlı",
                ),
                selected = prefs.breathingSpeed,
                enabled = prefs.breathing,
                onSelect = { prefs.updateBreathingSpeed(it) },
            )

            SwitchRow(
                title = "Bağlanırken dönen yay",
                checked = prefs.spinner,
                onChange = { prefs.updateSpinner(it) },
            )
            SwitchRow(
                title = "Hata titremesi",
                checked = prefs.errorShake,
                onChange = { prefs.updateErrorShake(it) },
            )
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> ChipRow(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    enabled: Boolean,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (value, name) ->
                FilterChip(
                    selected = value == selected,
                    onClick = { onSelect(value) },
                    enabled = enabled,
                    label = { Text(name) },
                )
            }
        }
    }
}
