package com.mist.vm

import android.app.Application

class MistApp : Application() {
    override fun onCreate() {
        super.onCreate()
        try { ContainerEngine.startup(this) }
        catch (e: Throwable) { android.util.Log.e("MistApp", "container startup failed: ${e.message}", e) }
    }

    override fun onTerminate() {
        super.onTerminate()
        try { ContainerEngine.shutdown() } catch (_: Throwable) {}
    }
}
