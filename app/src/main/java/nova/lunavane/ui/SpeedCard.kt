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
                        text = "Tepe (indirme) $pn $pu",
                        fontSize = 13.sp,
                        color = th.muted,
                    )
                }
            }
        }
    } else {
        TextButton(onClick = { sheetOpen = true }) {
            Text("Hız kartı kapalı - ayarlar", color = th.muted)
        }
    }

    if (sheetOpen) {
        SpeedSettingsSheet(prefs, th, setPrefs) { sheetOpen = false }
    }
}

@Composable
private fun SpeedSide(
    label: String,
    bytesPerSec: Float,
    p: SpeedPrefs,
    th: SpeedTheme,
    modifier: Modifier,
) {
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
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = th.muted,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        Text(text = label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = th.muted)
    }
}

@Composable
private fun SpeedGraph(
    hd: List<Float>,
    hu: List<Float>,
    p: SpeedPrefs,
    modifier: Modifier,
) {
    val n = p.histSec
    val d = hd.takeLast(n)
    val u = hu.takeLast(n)
    val capBps = p.capMbps / 8f * 1_000_000f
    val peak = d.maxOrNull() ?: 0f
    val top = (if (p.fixedScale) capBps else maxOf(peak, 500_000f)) * 1.1f
    Canvas(modifier) {
        if (d.isEmpty()) return@Canvas
        val w = size.width
        val h = size.height
        fun x(i: Int) = (i + (n - d.size)).toFloat() / (n - 1) * w
        fun y(v: Float) = h - 2f - (v / top).coerceIn(0f, 1.2f) * (h - 6f)
        val brush = Brush.verticalGradient(
            colors = (0..8).map { k -> speedColor(intensity(top * (8 - k) / 8f, p), p) },
            startY = 0f,
            endY = h,
        )
        if (p.graphStyle == 2) {
            val bw = w / n
            d.forEachIndexed { i, v ->
                val top0 = y(v)
                drawRect(
                    color = speedColor(intensity(v, p), p),
                    topLeft = Offset(x(i) - bw * 0.4f, top0),
                    size = Size(bw * 0.8f, h - top0),
                )
            }
            return@Canvas
        }
        if (d.size < 2) return@Canvas
        val path = Path()
        d.forEachIndexed { i, v ->
            if (i == 0) path.moveTo(x(i), y(v)) else path.lineTo(x(i), y(v))
        }
        if (p.graphStyle == 0) {
            val area = Path().apply {
                addPath(path)
                lineTo(x(d.lastIndex), h)
                lineTo(x(0), h)
                close()
            }
            drawPath(area, brush, alpha = 0.25f)
        }
        drawPath(
            path,
            brush,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        if (p.upLine && u.size >= 2) {
            val up = Path()
            u.forEachIndexed { i, v ->
                if (i == 0) up.moveTo(x(i), y(v)) else up.lineTo(x(i), y(v))
            }
            drawPath(
                up,
                brush,
                alpha = 0.55f,
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 10f)),
                ),
            )
        }
    }
}

// ---------- Ayar paneli ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpeedSettingsSheet(
    p: SpeedPrefs,
    th: SpeedTheme,
    setPrefs: (SpeedPrefs) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = th.card,
        contentColor = th.ink,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Hız kartı", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            SwitchRow("Hız kartı", p.enabled) { setPrefs(p.copy(enabled = it)) }
            SwitchRow("Hız grafiği", p.graph) { setPrefs(p.copy(graph = it)) }
            SwitchRow("Yükleme çizgisi", p.upLine) { setPrefs(p.copy(upLine = it)) }
            SwitchRow("Yükleme solda, indirme sağda", p.uploadLeft) {
                setPrefs(p.copy(uploadLeft = it))
            }
            SwitchRow("Hız arttıkça kırmızıya kaysın", p.redShift) {
                setPrefs(p.copy(redShift = it))
            }
            ChipsRow("Birim", listOf("Otomatik", "KB/s", "MB/s", "Mbps"), p.unit.ordinal) {
                setPrefs(p.copy(unit = SpeedUnit.values()[it]))
            }
            ChipsRow("Rakam boyutu", listOf("Küçük", "Orta", "Büyük"), p.size) {
                setPrefs(p.copy(size = it))
            }
            ChipsRow("Grafik stili", listOf("Alan", "Çizgi", "Çubuk"), p.graphStyle) {
                setPrefs(p.copy(graphStyle = it))
            }
            ChipsRow(
                "Grafik süresi",
                listOf("30 sn", "60 sn", "2 dk"),
                listOf(30, 60, 120).indexOf(p.histSec).coerceAtLeast(0),
            ) { setPrefs(p.copy(histSec = listOf(30, 60, 120)[it])) }
            ChipsRow(
                "Grafik ölçeği",
                listOf("Sabit", "Otomatik"),
                if (p.fixedScale) 0 else 1,
            ) { setPrefs(p.copy(fixedScale = it == 0)) }
            ChipsRow(
                "Renk eğrisi",
                listOf("Logaritmik", "Doğrusal"),
                if (p.logCurve) 0 else 1,
            ) { setPrefs(p.copy(logCurve = it == 0)) }
            SliderRow("Başlangıç tonu", "${p.hue.roundToInt()}°", p.hue, 0f..360f, th) {
                setPrefs(p.copy(hue = it))
            }
            SliderRow(
                "En düşük yoğunluk",
                "%${(p.low * 100).roundToInt()}",
                p.low,
                0f..0.8f,
                th,
            ) { setPrefs(p.copy(low = it)) }
            SliderRow(
                "Tam renk hızı",
                "${p.capMbps.roundToInt()} Mbps",
                p.capMbps,
                5f..200f,
                th,
            ) { setPrefs(p.copy(capMbps = (it / 5f).roundToInt() * 5f)) }
            SliderRow(
                "Yumuşatma",
                "%${(p.smooth * 100).roundToInt()}",
                p.smooth,
                0f..0.9f,
                th,
            ) { setPrefs(p.copy(smooth = it)) }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text = label, modifier = Modifier.weight(1f), fontSize = 16.sp)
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
        Text(text = title, fontSize = 16.sp)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEachIndexed { i, o ->
                FilterChip(selected = i == selected, onClick = { onSelect(i) }, label = { Text(o) })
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
    th: SpeedTheme,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = title, fontSize = 16.sp)
            Text(text = valueText, color = th.muted)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

// ---------- Bağlan / kes sürgüsü ----------

@Composable
internal fun ConnectSlider(
    connected: Boolean,
    enabled: Boolean,
    pending: Boolean,
    onToggle: () -> Unit,
) {
    val green = Color(0xFF2E9E5B)
    val red = Color(0xFFD64545)
    val trackColor by animateColorAsState(
        targetValue = if (connected) green else red,
        animationSpec = tween(250),
        label = "connect-track",
    )
    val trackW = 168.dp
    val trackH = 44.dp
    val pad = 4.dp
    val thumb = trackH - pad * 2
    val travelPx = with(LocalDensity.current) { (trackW - thumb - pad * 2).toPx() }
    val target = if (connected) 1f else 0f
    val frac by animateFloatAsState(target, tween(220), label = "connect-thumb")
    var drag by remember { mutableStateOf<Float?>(null) }
    val shown = drag ?: frac

    Box(
        modifier = Modifier
            .width(trackW)
            .height(trackH)
            .alpha(if (enabled && !pending) 1f else 0.55f)
            .clip(CircleShape)
            .background(trackColor)
            .semantics {
                role = Role.Switch
                stateDescription = if (connected) "Bağlı" else "Kesik"
            }
            .pointerInput(enabled, connected) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { drag = target },
                    onHorizontalDrag = { change, amount ->
                        change.consume()
                        drag = ((drag ?: target) + amount / travelPx).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        val f = drag ?: target
                        drag = null
                        if ((f > 0.5f) != connected) onToggle()
                    },
                    onDragCancel = { drag = null },
                )
            }
            .clickable(enabled = enabled, onClick = onToggle),
    ) {
        Text(
            text = if (connected) "Bağlı" else "Kesik",
            modifier = Modifier
                .align(if (connected) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 18.dp),
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(pad)
                .offset { IntOffset((shown * travelPx).roundToInt(), 0) }
                .size(thumb)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}
