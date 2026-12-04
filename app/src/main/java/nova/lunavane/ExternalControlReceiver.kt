package nova.lunavane

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import nova.lunavane.vpn.ZeroTierVpnService

internal class ExternalControlReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            ACTION_EXT_CONNECT -> runCatching {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, ZeroTierVpnService::class.java)
                        .setAction(ZeroTierVpnService.ACTION_CONNECT),
                )
            }
            ACTION_EXT_DISCONNECT -> runCatching {
                context.startService(
                    Intent(context, ZeroTierVpnService::class.java)
                        .setAction(ZeroTierVpnService.ACTION_DISCONNECT),
                )
            }
        }
    }

    companion object {
        const val ACTION_EXT_CONNECT = "nova.lunavane.EXT_CONNECT"
        const val ACTION_EXT_DISCONNECT = "nova.lunavane.EXT_DISCONNECT"
    }
}
