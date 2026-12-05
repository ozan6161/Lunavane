package nova.lunavane

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

data class AutoTunnelSettings(
    val enabled: Boolean = false,
    val mobileTunnel: Boolean = true,
)

object AutoTunnelStore {
    private const val PREFS = "nova_auto_tunnel"

    fun read(context: Context): AutoTunnelSettings {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return AutoTunnelSettings(
            enabled = p.getBoolean("enabled", false),
            mobileTunnel = p.getBoolean("mobile", true),
        )
    }

    fun setEnabled(context: Context, value: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit { putBoolean("enabled", value) }
    }

    fun setMobileTunnel(context: Context, value: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit { putBoolean("mobile", value) }
    }
}

object AutoTunnelMonitor {
    const val ACTION = "nova.lunavane.AUTO_TUNNEL_NETWORK"

    private var watchJob: Job? = null

    /** Ayara göre ağ izlemesini kurar veya kaldırır. Açılışta ve ayar değişince çağrılır. */
    fun apply(context: Context) {
        val app = context.applicationContext
        val cm = app.getSystemService(ConnectivityManager::class.java) ?: run {
            DiagnosticLog.append("Auto tunnel: no ConnectivityManager")
            return
        }
        val wifi = pending(app, 1)
        val cell = pending(app, 2)
        runCatching { cm.unregisterNetworkCallback(wifi) }
        runCatching { cm.unregisterNetworkCallback(cell) }
        watchJob?.cancel()
        watchJob = null
        val settings = AutoTunnelStore.read(app)
        DiagnosticLog.append(
            "Auto tunnel: apply enabled=${settings.enabled} mobile=${settings.mobileTunnel}",
        )
        if (!settings.enabled) return
        runCatching {
            cm.registerNetworkCallback(request(NetworkCapabilities.TRANSPORT_WIFI), wifi)
            cm.registerNetworkCallback(request(NetworkCapabilities.TRANSPORT_CELLULAR), cell)
            DiagnosticLog.append("Auto tunnel: watching networks")
        }.onFailure {
            DiagnosticLog.append("Auto tunnel: could not watch networks: ${it.message}")
        }
        // Tünel aktif olduğu anda Wi-Fi kontrolünü tekrar çalıştır
        watchJob = CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            TunnelState.state.map { it.tunnelActive }.distinctUntilChanged().collect { active ->
                if (active) {
                    app.sendBroadcast(
                        Intent(app, AutoTunnelReceiver::class.java).setAction(ACTION),
                    )
                }
            }
        }
    }

    private fun request(transport: Int) = NetworkRequest.Builder()
        .addTransportType(transport)
        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
        .build()

    private fun pending(context: Context, code: Int): PendingIntent {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        return PendingIntent.getBroadcast(
            context, code,
            Intent(context, AutoTunnelReceiver::class.java).setAction(ACTION),
            flags,
        )
    }
}

class AutoTunnelReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val settings = AutoTunnelStore.read(app)
        DiagnosticLog.append("Auto tunnel: network event, enabled=${settings.enabled}")
        if (!settings.enabled) return
        val result = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                delay(1500) // ağ listesinin oturması için
                decide(app, settings)
            } catch (e: Exception) {
                DiagnosticLog.append("Auto tunnel: decide failed: ${e.javaClass.simpleName}: ${e.message}")
            } finally {
                result.finish()
            }
        }
    }

    private fun decide(context: Context, settings: AutoTunnelSettings) {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return
        var wifi = false
        var cell = false
        @Suppress("DEPRECATION")
        for (network in cm.allNetworks) {
            val caps = cm.getNetworkCapabilities(network) ?: continue
            if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ||
                !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            ) continue
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) wifi = true
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) cell = true
        }
        val active = TunnelState.state.value.tunnelActive
        DiagnosticLog.append("Auto tunnel: wifi=$wifi cell=$cell active=$active")
        when {
            wifi -> if (active) send(context, "nova.lunavane.EXT_DISCONNECT")
            cell && settings.mobileTunnel -> if (!active) send(context, "nova.lunavane.EXT_CONNECT")
        }
    }

    private fun send(context: Context, action: String) {
        DiagnosticLog.append("Auto tunnel: $action")
        context.sendBroadcast(
            Intent(action).setClass(context, ExternalControlReceiver::class.java),
        )
    }
}
