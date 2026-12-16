package com.mist.vm

import android.app.Application
import android.content.Context
import android.util.Log

// Reflection-based wrapper around VirtualApp so we don't hard-depend on
// any specific fork's API surface. Missing classes/fields/methods are
// silently skipped — the app keeps running with a no-op backend.
object ContainerEngine {
    private const val TAG = "ContainerEngine"
    private const val VC_CLASS = "com.lody.virtual.client.core.VirtualCore"
    private const val DEVICE_INFO_CLASS = "com.lody.virtual.remote.DeviceInfo"

    private fun vc(): Any? {
        return try {
            val cls = Class.forName(VC_CLASS)
            cls.getMethod("get").invoke(null)
        } catch (e: Throwable) {
            Log.w(TAG, "VirtualCore not found: ${e.message}")
            null
        }
    }

    fun startup(app: Application) {
        try {
            val vc = vc() ?: return
            val m = vc.javaClass.getMethod("startup", Context::class.java)
            m.invoke(vc, app)
            Log.i(TAG, "VirtualCore startup OK")
        } catch (e: Throwable) {
            Log.e(TAG, "startup failed: ${e.message}", e)
        }
    }

    fun shutdown() {
        try {
            val vc = vc() ?: return
            vc.javaClass.getMethod("shutdown").invoke(vc)
        } catch (e: Throwable) {
            Log.e(TAG, "shutdown failed: ${e.message}")
        }
    }

    fun createUser(userId: Int): Boolean {
        return try {
            val vc = vc() ?: return false
            val m = vc.javaClass.getMethod("createNewUser", Int::class.javaPrimitiveType)
            (m.invoke(vc, userId) as? Boolean) ?: true
        } catch (e: Throwable) {
            Log.e(TAG, "createUser failed: ${e.message}")
            false
        }
    }

    fun deleteUser(userId: Int): Boolean {
        return try {
            val vc = vc() ?: return false
            val m = vc.javaClass.getMethod("deleteUser", Int::class.javaPrimitiveType)
            (m.invoke(vc, userId) as? Boolean) ?: true
        } catch (e: Throwable) {
            Log.e(TAG, "deleteUser failed: ${e.message}")
            false
        }
    }

    fun installApk(apkPath: String, userId: Int): Boolean {
        return try {
            val vc = vc() ?: return false
            val m = vc.javaClass.getMethod(
                "installPackageAsUser",
                String::class.java,
                Int::class.javaPrimitiveType
            )
            m.invoke(vc, apkPath, userId)
            Log.i(TAG, "installApk OK: $apkPath -> user $userId")
            true
        } catch (e: Throwable) {
            Log.e(TAG, "installApk failed: ${e.message}", e)
            false
        }
    }

    fun getInstalledApps(userId: Int): List<String> {
        return try {
            val vc = vc() ?: return emptyList()
            val m = vc.javaClass.getMethod("getInstalledApps", Int::class.javaPrimitiveType)
            val list = m.invoke(vc, userId) as? List<*> ?: return emptyList()
            list.mapNotNull { item ->
                try {
                    item?.javaClass?.getField("packageName")?.get(item) as? String
                } catch (_: Throwable) {
                    try { item?.javaClass?.getMethod("getPackageName")?.invoke(item) as? String }
                    catch (_: Throwable) { null }
                }
            }
        } catch (e: Throwable) {
            Log.e(TAG, "getInstalledApps failed: ${e.message}")
            emptyList()
        }
    }

    fun launchApp(packageName: String, userId: Int): Boolean {
        return try {
            val vc = vc() ?: return false
            val m = vc.javaClass.getMethod(
                "launchApp",
                String::class.java,
                Int::class.javaPrimitiveType
            )
            val r = m.invoke(vc, packageName, userId)
            val ok = (r as? Boolean) ?: true
            Log.i(TAG, "launchApp $packageName -> user $userId = $ok")
            ok
        } catch (e: Throwable) {
            Log.e(TAG, "launchApp failed: ${e.message}", e)
            false
        }
    }

    fun applyIdentity(identity: DeviceIdentity, userId: Int) {
        try {
            val vc = vc() ?: return
            val diClass = Class.forName(DEVICE_INFO_CLASS)
            val di = diClass.getDeclaredConstructor().newInstance()

            setIfExists(di, "deviceId", identity.imei)
            setIfExists(di, "imei", identity.imei)
            setIfExists(di, "serial", identity.serial)
            setIfExists(di, "androidId", identity.androidId)
            setIfExists(di, "wifiMac", identity.macWifi)
            setIfExists(di, "macWifi", identity.macWifi)
            setIfExists(di, "macAddress", identity.macWifi)
            setIfExists(di, "bluetoothMac", identity.macBluetooth)
            setIfExists(di, "brand", identity.brand)
            setIfExists(di, "model", identity.model)
            setIfExists(di, "manufacturer", identity.manufacturer)
            setIfExists(di, "fingerprint", identity.buildFingerprint)
            setIfExists(di, "release", identity.androidVersion)
            setIfExists(di, "sdkInt", identity.sdk)
            setIfExists(di, "screenWidth", identity.screenWidth)
            setIfExists(di, "screenHeight", identity.screenHeight)
            setIfExists(di, "densityDpi", (identity.density * 160).toInt())
            setIfExists(di, "locale", identity.locale)
            setIfExists(di, "simSerial", identity.imei)
            setIfExists(di, "simOperator", identity.simMcc + identity.simMnc)
            setIfExists(di, "simOperatorName", identity.simCarrier)

            vc.javaClass.getMethod("setVirtualDeviceInfo", diClass).invoke(vc, di)
            Log.i(TAG, "applyIdentity OK for user $userId")
        } catch (e: Throwable) {
            Log.e(TAG, "applyIdentity failed: ${e.message}", e)
        }
    }

    private fun setIfExists(target: Any, fieldName: String, value: Any?) {
        try {
            val f = target.javaClass.getDeclaredField(fieldName)
            f.isAccessible = true
            val t = f.type
            val coerced: Any? = when {
                value == null -> null
                t == String::class.java -> value.toString()
                t == Int::class.javaPrimitiveType || t == Int::class.javaObjectType ->
                    (value as? Int) ?: value.toString().toIntOrNull() ?: 0
                t == Long::class.javaPrimitiveType || t == Long::class.javaObjectType ->
                    (value as? Long) ?: value.toString().toLongOrNull() ?: 0L
                t == Boolean::class.javaPrimitiveType || t == Boolean::class.javaObjectType ->
                    (value as? Boolean) ?: false
                else -> value
            }
            f.set(target, coerced)
        } catch (_: Throwable) { /* field doesn't exist on this fork — skip */ }
    }
}
