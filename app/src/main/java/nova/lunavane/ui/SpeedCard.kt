package nova.lunavane.ui

import android.content.Context
import android.content.SharedPreferences
import android.net.TrafficStats
import android.os.Process
import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

internal enum class SpeedUnit { AUTO, KBS, MBS, MBPS }

internal data class SpeedPrefs(
    val enabled: Boolean = true,
    val uploadLeft: Boolean = true,
    val unit: SpeedUnit = SpeedUnit.MBPS,
    val size: Int = 1,
    val redShift: Boolean = true,
    val hue: Float = 205f,
    val low: Float = 0.2f,
    val logCurve: Boolean = true,
    val capMbps: Float = 50f,
    val smooth: Float = 0.5f,
)

private fun loadSpeedPrefs(sp: SharedPreferences): SpeedPrefs {
    val d = SpeedPrefs()
    return SpeedPrefs(
        enabled = sp.getBoolean("enabled", d.enabled),
        uploadLeft = sp.getBoolean("uploadLeft", d.uploadLeft),
        unit = SpeedUnit.values().getOrElse(sp.getInt("unit", d.unit.ordinal)) { d.unit },
        size = sp.getInt("size", d.size),
        redShift = sp.getBoolean("redShift", d.redShift),
        hue = sp.getFloat("hue", d.hue),
        low = sp.getFloat("low", d.low),
        logCurve = sp.getBoolean("logCurve", d.logCurve),
        capMbps = sp.getFloat("capMbps", d.capMbps),
        smooth = sp.getFloat("smooth", d.smooth),
    )
}

private fun saveSpeedPrefs(sp: SharedPreferences, p: SpeedPrefs) {
    sp.edit()
        .putBoolean("enabled", p.enabled)
        .putBoolean("uploadLeft", p.uploadLeft)
        .putInt("unit", p.unit.ordinal)
        .putInt("size", p.size)
        .putBoolean("redShift", p.redShift)
        .putFloat("hue", p.hue)
        .putFloat("low", p.low)
        .putBoolean("logCurve", p.logCurve)
        .putFloat("capMbps", p.capMbps)
        .putFloat("smooth", p.smooth)
        .apply()
}

@Composable
private fun rememberSpeedPrefs(): Pair<SpeedPrefs, (SpeedPrefs) -> Unit> {
    val sp = LocalContext.current.applicationContext
        .getSharedPreferences("lv_speed", Context.MODE_PRIVATE)
    var prefs by remember { mutableStateOf(loadSpeedPrefs(sp)) }
    return prefs to { n: SpeedPrefs ->
        prefs = n
        saveSpeedPrefs(sp, n)
    }
}

/** Lunavane uygulamasının kendi trafiği (bayt/sn): indirme, yükleme. */
@Composable
private fun rememberTunnelSpeed(active: Boolean, smooth: Float): Pair<Float, Float> {
    var down by remember { mutableStateOf(0f) }
    var up by remember { mutableStateOf(0f) }
    val a by rememberUpdatedState(smooth)
    LaunchedEffect(active) {
        down = 0f
        up = 0f
        if (!active) return@LaunchedEffect
        val uid = Process.myUid()
        var lastRx = TrafficStats.getUidRxBytes(uid)
        var lastTx = TrafficStats.getUidTxBytes(uid)
        var lastT = SystemClock.elapsedRealtime()
        while (true) {
            delay(1000)
            val rx = TrafficStats.getUidRxBytes(uid)
            val tx = TrafficStats.getUidTxBytes(uid)
            val t = SystemClock.elapsedRealtime()
            val dt = (t - lastT) / 1000f
            if (rx >= 0 && tx >= 0 && lastRx >= 0 && lastTx >= 0 && dt > 0f) {
                val dr = (rx - lastRx).coerceAtLeast(0L) / dt
                val du = (tx - lastTx).coerceAtLeast(0L) / dt
                down = down * a + dr * (1f - a)
                up = up * a + du * (1f - a)
            }
            lastRx = rx
            lastTx = tx
            lastT = t
        }
    }
    return down to up
}

private fun intensity(bytesPerSec: Float, p: SpeedPrefs): Float {
    val v = bytesPerSec / 1_000_000f
    val m = p.capMbps / 8f
    val t = if (p.logCurve) ln(1f + v / 0.05f) / ln(1f + m / 0.05f) else v / m
    return t.coerceIn(0f, 1f)
}

private fun speedColor(t: Float, p: SpeedPrefs): Color {
    val hue = if (p.redShift) p.hue * (1f - t) else p.hue
    val s = 0.15f + 0.75f * (p.low + (1f - p.low) * t)
    val l = 0.62f - 0.12f * t
    return Color.hsl(hue.coerceIn(0f, 360f), s.coerceIn(0f, 1f), l)
}

private fun formatSpeed(bytesPerSec: Float, unit: SpeedUnit): Pair<String, String> {
    val mb = bytesPerSec / 1_000_000f
    return when {
        unit == SpeedUnit.MBS || (unit == SpeedUnit.AUTO && mb >= 1f) ->
            String.format(Locale.getDefault(), if (mb < 10f) "%.2f" else "%.1f", mb) to "MB/s"
        unit == SpeedUnit.MBPS -> {
            val m = mb * 8f
            String.format(Locale.getDefault(), if (m < 10f) "%.2f" else "%.1f", m) to "Mbps"
        }
        else -> (bytesPerSec / 1000f).roundToInt().toString() to "KB/s"
    }
}

@Composable
internal fun SpeedCard(active: Boolean) {
    val (prefs, setPrefs) = rememberSpeedPrefs()
    val (down, up) = rememberTunnelSpeed(active, prefs.smooth)
    var sheetOpen by rememberSaveable { mutableStateOf(false) }

    if (prefs.enabled) {
        Card(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .clickable { sheetOpen = true },
            shape = MaterialTheme.shapes.large,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (prefs.uploadLeft) {
                    SpeedSide("Yükleme", up, prefs, Modifier.weight(1f))
                    SpeedSide("İndirme", down, prefs, Modifier.weight(1f))
                } else {
                    SpeedSide("İndirme", down, prefs, Modifier.weight(1f))
                    SpeedSide("Yükleme", up, prefs, Modifier.weight(1f))
                }
            }
        }
    } else {
        TextButton(onClick = { sheetOpen = true }) { Text("Hız kartı kapalı - ayarlar") }
    }

    if (sheetOpen) {
        SpeedSettingsSheet(prefs, setPrefs) { sheetOpen = false }
    }
}

@Composable
private fun SpeedSide(label: String, bytesPerSec: Float, p: SpeedPrefs, modifier: Modifier) {
    val (num, unit) = formatSpeed(bytesPerSec, p.unit)
    val fontSize = when (p.size) {
        0 -> 28.sp
        2 -> 54.sp
        else -> 40.sp
    }
    val color by animateColorAsState(
        targetValue = speedColor(intensity(bytesPerSec, p), p),
        animationSpec = tween(400),
        label = "speed-color",
    )
    Column(modifier) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = num,
                fontSize = fontSize,
                fontWeight = FontWeight.ExtraBold,
                color = color,
                maxLines = 1,
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpeedSettingsSheet(
    p: SpeedPrefs,
    setPrefs: (SpeedPrefs) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Hız kartı",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            SwitchRow("Hız kartı", p.enabled) { setPrefs(p.copy(enabled = it)) }
            SwitchRow("Yükleme solda, indirme sağda", p.uploadLeft) {
                setPrefs(p.copy(uploadLeft = it))
            }
            ChipsRow(
                "Birim",
                listOf("Otomatik", "KB/s", "MB/s", "Mbps"),
                p.unit.ordinal,
            ) { setPrefs(p.copy(unit = SpeedUnit.values()[it])) }
            ChipsRow("Rakam boyutu", listOf("Küçük", "Orta", "Büyük"), p.size) {
                setPrefs(p.copy(size = it))
            }
            SwitchRow("Hız arttıkça kırmızıya kaysın", p.redShift) {
                setPrefs(p.copy(redShift = it))
            }
            SliderRow("Başlangıç tonu", "${p.hue.roundToInt()}°", p.hue, 0f..360f) {
                setPrefs(p.copy(hue = it))
            }
            SliderRow(
                "En düşük yoğunluk",
                "%${(p.low * 100).roundToInt()}",
                p.low,
                0f..0.8f,
            ) { setPrefs(p.copy(low = it)) }
            ChipsRow(
                "Renk eğrisi",
                listOf("Logaritmik", "Doğrusal"),
                if (p.logCurve) 0 else 1,
            ) { setPrefs(p.copy(logCurve = it == 0)) }
            SliderRow(
                "Tam renk hızı",
                "${p.capMbps.roundToInt()} Mbps",
                p.capMbps,
                5f..200f,
            ) { setPrefs(p.copy(capMbps = (it / 5f).roundToInt() * 5f)) }
            SliderRow(
                "Yumuşatma",
                "%${(p.smooth * 100).roundToInt()}",
                p.smooth,
                0f..0.9f,
            ) { setPrefs(p.copy(smooth = it)) }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChipsRow(
    title: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEachIndexed { i, o ->
                FilterChip(
                    selected = i == selected,
                    onClick = { onSelect(i) },
                    label = { Text(o) },
                )
            }
        }
    }
}

@Composable
private fun SliderRow(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = valueText,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}
