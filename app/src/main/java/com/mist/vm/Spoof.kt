package com.mist.vm

import com.lody.virtual.client.core.VirtualCore

object Spoof {
    fun applyIdentity(identity: DeviceIdentity, userId: Int) {
        try {
            val vc = VirtualCore.get()
            val clazz = Class.forName("com.lody.virtual.remote.DeviceInfo")
            val info = clazz.getDeclaredConstructor().newInstance()

            set(clazz, info, "brand", identity.brand)
            set(clazz, info, "model", identity.model)
            set(clazz, info, "manufacturer", identity.manufacturer)
            set(clazz, info, "androidId", identity.androidId)
            set(clazz, info, "imei", identity.imei)
            set(clazz, info, "deviceId", identity.imei)
            set(clazz, info, "macAddress", identity.macWifi)
            set(clazz, info, "macWifi", identity.macWifi)
            set(clazz, info, "macBluetooth", identity.macBluetooth)
            set(clazz, info, "serial", identity.serial)
            set(clazz, info, "fingerprint", identity.buildFingerprint)
            set(clazz, info, "sdkInt", identity.sdk)
            set(clazz, info, "release", identity.androidVersion)
            set(clazz, info, "simSerial", identity.imei)
            set(clazz, info, "simOperator", identity.simMcc + identity.simMnc)
            set(clazz, info, "simOperatorName", identity.simCarrier)

            val perUser = vc.javaClass.methods.firstOrNull {
                it.name == "setVirtualDeviceInfo" &&
                it.parameterTypes.size == 2 &&
                it.parameterTypes[0] == Int::class.javaPrimitiveType
            }
            if (perUser != null) perUser.invoke(vc, userId, info)
            else vc.javaClass.getMethod("setVirtualDeviceInfo", clazz).invoke(vc, info)
        } catch (e: Throwable) {
            android.util.Log.e("MistSpoof", "spoof failed: ${e.message}", e)
        }
    }

    private fun set(clazz: Class<*>, target: Any, name: String, value: Any?) {
        try {
            val f = clazz.getDeclaredField(name)
            f.isAccessible = true
            f.set(target, value)
        } catch (_: Throwable) {}
    }
}
