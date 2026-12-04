package nova.lunavane

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import nova.lunavane.vpn.ZeroTierVpnService

internal class ExternalControlReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        DiagnosticLog.append("Ext: received $action")
        try {
            when (action) {
                ACTION_EXT_CONNECT -> ContextCompat.startForegroundService(
                    context,
                    Intent(context, ZeroTierVpnService::class.java)
                        .setAction(ZeroTierVpnService.ACTION_CONNECT),
                )
                ACTION_EXT_DISCONNECT -> context.startService(
                    Intent(context, ZeroTierVpnService::class.java)
                        .setAction(ZeroTierVpnService.ACTION_DISCONNECT),
                )
            }
            DiagnosticLog.append("Ext: $action handled")
        } catch (e: Exception) {
            DiagnosticLog.append("Ext: $action failed: ${e.javaClass.simpleName}: ${e.message}")
        }
    }

    companion object {
        const val ACTION_EXT_CONNECT = "nova.lunavane.EXT_CONNECT"
        const val ACTION_EXT_DISCONNECT = "nova.lunavane.EXT_DISCONNECT"
    }
}
