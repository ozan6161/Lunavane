package nova.lunavane.ui

import android.content.Context
import android.content.SharedPreferences
import android.net.TrafficStats
import android.os.Process
import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

// ---------- Tema (HTML önizlemedeki renkler) ----------

private data class SpeedTheme(
    val card: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
)

@Composable
private fun speedTheme(): SpeedTheme {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return if (dark) {
        SpeedTheme(Color(0xFF171A20), Color(0xFFECEEF2), Color(0xFF8A93A2), Color(0xFF262A32))
    } else {
        SpeedTheme(Color(0xFFFFFFFF), Color(0xFF15171C), Color(0xFF667085), Color(0xFFE2E5EA))
    }
}

// ---------- Ayarlar ----------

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
    val graph: Boolean = true,
    val upLine: Boolean = true,
    val graphStyle: Int = 0,
    val histSec: Int = 60,
    val fixedScale: Boolean = true,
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
        graph = sp.getBoolean("graph", d.graph),
        upLine = sp.getBoolean("upLine", d.upLine),
        graphStyle = sp.getInt("graphStyle", d.graphStyle),
        histSec = sp.getInt("histSec", d.histSec),
        fixedScale = sp.getBoolean("fixedScale", d.fixedScale),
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
        .putBoolean("graph", p.graph)
        .putBoolean("upLine", p.upLine)
        .putInt("graphStyle", p.graphStyle)
        .putInt("histSec", p.histSec)
        .putBoolean("fixedScale", p.fixedScale)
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

// ---------- Hız ölçümü (Lunavane uygulamasının kendi trafiği) ----------

private data class SpeedState(
    val down: Float = 0f,
    val up: Float = 0f,
    val hd: List<Float> = emptyList(),
    val hu: List<Float> = emptyList(),
)

@Composable
private fun rememberTunnelSpeed(active: Boolean, smooth: Float): SpeedState {
    var st by remember { mutableStateOf(SpeedState()) }
    val a by rememberUpdatedState(smooth)
    LaunchedEffect(active) {
        st = SpeedState()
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
                val nd = st.down * a + dr * (1f - a)
                val nu = st.up * a + du * (1f - a)
                st = SpeedState(nd, nu, (st.hd + nd).takeLast(120), (st.hu + nu).takeLast(120))
            }
            lastRx = rx
            lastTx = tx
            lastT = t
        }
    }
    return st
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

// ---------- Hız kartı ----------

@Composable
internal fun SpeedCard(active: Boolean) {
    val (prefs, setPrefs) = rememberSpeedPrefs()
    val st = rememberTunnelSpeed(active, prefs.smooth)
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    val th = speedTheme()

    if (prefs.enabled) {
        Card(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .clickable { sheetOpen = true },
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = th.card, contentColor = th.ink),
            border = BorderStroke(1.dp, th.line),
        ) {
            Column(Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (prefs.uploadLeft) {
                        SpeedSide("Yükleme", st.up, prefs, th, Modifier.weight(1f))
                        SpeedSide("İndirme", st.down, prefs, th, Modifier.weight(1f))
                    } else {
                        SpeedSide("İndirme", st.down, prefs, th, Modifier.weight(1f))
                        SpeedSide("Yükleme", st.up, prefs, th, Modifier.weight(1f))
                    }
                }
                if (prefs.graph) {
                    Spacer(Modifier.height(14.dp))
                    SpeedGraph(
                        hd = st.hd,
                        hu = st.hu,
                        p = prefs,
                        modifier = Modifier.fillMaxWidth().height(96.dp),
                    )
                    val peak = st.hd.takeLast(prefs.histSec).maxOrNull() ?: 0f
                    val (pn, pu) = formatSpeed(peak, prefs.unit)
                    Spacer(Modifier.height(8.dp))
                    Text(
