package nova.lunavane

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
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
    /** Ayara göre izleme servisini başlatır veya durdurur. Açılışta ve ayar değişince çağrılır. */
    fun apply(context: Context) {
        val app = context.applicationContext
        val settings = AutoTunnelStore.read(app)
        DiagnosticLog.append(
            "Auto tunnel: apply enabled=${settings.enabled} mobile=${settings.mobileTunnel}",
        )
        val intent = Intent(app, AutoTunnelService::class.java)
        if (settings.enabled) {
            try {
                ContextCompat.startForegroundService(app, intent)
            } catch (e: Exception) {
                DiagnosticLog.append("Auto tunnel: service start failed: ${e.javaClass.simpleName}: ${e.message}")
            }
        } else {
            app.stopService(intent)
        }
    }
}

class AutoTunnelService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var decideJob: Job? = null
    private var registered = false

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = trigger("available")
        override fun onLost(network: Network) = trigger("lost")
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAsForeground()
        if (!registered) {
            val cm = getSystemService(ConnectivityManager::class.java)
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                .build()
            try {
                cm.registerNetworkCallback(request, callback)
                registered = true
                DiagnosticLog.append("Auto tunnel: watching networks")
            } catch (e: Exception) {
                DiagnosticLog.append("Auto tunnel: could not watch networks: ${e.message}")
            }
            scope.launch {
                TunnelState.state.map { it.tunnelActive }.distinctUntilChanged().collect { active ->
                    if (active) trigger("tunnel active")
                }
            }
        }
        trigger("start")
        return START_STICKY
    }

    override fun onDestroy() {
        if (registered) {
            runCatching {
                getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(callback)
            }
            registered = false
        }
        scope.cancel()
        super.onDestroy()
    }

    private fun trigger(reason: String) {
        DiagnosticLog.append("Auto tunnel: network event ($reason)")
        decideJob?.cancel()
        decideJob = scope.launch {
            delay(1500) // ağ listesinin oturması için
            try {
                decide()
            } catch (e: Exception) {
                DiagnosticLog.append("Auto tunnel: decide failed: ${e.javaClass.simpleName}: ${e.message}")
            }
        }
    }

    private fun decide() {
        val app = applicationContext
        val settings = AutoTunnelStore.read(app)
        if (!settings.enabled) return
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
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
            wifi -> if (active) send("nova.lunavane.EXT_DISCONNECT")
            cell && settings.mobileTunnel -> if (!active) send("nova.lunavane.EXT_CONNECT")
        }
    }

    private fun send(action: String) {
        DiagnosticLog.append("Auto tunnel: $action")
        sendBroadcast(Intent(action).setClass(this, ExternalControlReceiver::class.java))
    }

    private fun startAsForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Auto tunnel", NotificationManager.IMPORTANCE_LOW),
        )
        val notification = Notification.Builder(this, CHANNEL)
            .setContentTitle("Auto tunnel")
            .setContentText("Watching Wi-Fi and mobile data")
            .setSmallIcon(applicationInfo.icon)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private companion object {
        const val CHANNEL = "auto_tunnel"
        const val NOTIFICATION_ID = 4107
    }
}

/** Eski yapıdan kalan alıcı; manifestte tanımlı olduğu için duruyor. */
class AutoTunnelReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AutoTunnelMonitor.apply(context)
    }
}
