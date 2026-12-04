package nova.lunavane

import android.app.Application

class LunavaneApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AutoTunnelMonitor.apply(this)
    }
}
