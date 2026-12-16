package com.mist.vm

import android.app.Application
import com.lody.virtual.client.core.VirtualCore

class MistApp : Application() {
    override fun onCreate() {
        super.onCreate()
        try { VirtualCore.get().startup(this) }
        catch (e: Throwable) { android.util.Log.e("MistApp", "VirtualCore startup failed: ${e.message}", e) }
    }

    override fun onTerminate() {
        super.onTerminate()
        try { VirtualCore.get().shutdown() } catch (_: Throwable) {}
    }
}
