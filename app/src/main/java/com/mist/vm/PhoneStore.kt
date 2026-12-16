package com.mist.vm

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class PhoneStore(context: Context) {
    private val file = File(context.filesDir, "phones.json")

    fun load(): MutableList<Phone> {
        if (!file.exists()) return mutableListOf()
        return try {
            val arr = JSONArray(file.readText())
            val out = mutableListOf<Phone>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val ident = o.getJSONObject("identity")
                val identity = DeviceIdentity(
                    brand = ident.optString("brand", "Xiaomi"),
                    model = ident.optString("model", "22101316G"),
                    manufacturer = ident.optString("manufacturer", "Xiaomi"),
                    androidVersion = ident.optString("androidVersion", "13"),
                    sdk = ident.optInt("sdk", 33),
                    buildFingerprint = ident.optString("buildFingerprint"),
                    androidId = ident.optString("androidId"),
                    imei = ident.optString("imei"),
                    macWifi = ident.optString("macWifi"),
                    macBluetooth = ident.optString("macBluetooth"),
                    serial = ident.optString("serial"),
                    screenWidth = ident.optInt("screenWidth", 1080),
                    screenHeight = ident.optInt("screenHeight", 2400),
                    density = ident.optDouble("density", 2.75).toFloat(),
                    locale = ident.optString("locale", "en-NG"),
                    timezone = ident.optString("timezone", "Africa/Lagos"),
                    simMcc = ident.optString("simMcc", "621"),
                    simMnc = ident.optString("simMnc", "20"),
                    simCarrier = ident.optString("simCarrier", "MTN"),
                    gpu = ident.optString("gpu", "Adreno 730")
                )
                out.add(Phone(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    identity = identity,
                    userId = o.optInt("userId", 1),
                    proxy = o.optString("proxy").takeIf { it.isNotBlank() },
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                ))
            }
            out
        } catch (e: Exception) { mutableListOf() }
    }

    fun save(phones: List<Phone>) {
        val arr = JSONArray()
        phones.forEach { p ->
            val o = JSONObject()
            o.put("id", p.id); o.put("name", p.name)
            o.put("userId", p.userId); o.put("createdAt", p.createdAt)
            p.proxy?.let { o.put("proxy", it) }
            val i = JSONObject()
            with(p.identity) {
                i.put("brand", brand); i.put("model", model)
                i.put("manufacturer", manufacturer)
                i.put("androidVersion", androidVersion); i.put("sdk", sdk)
                i.put("buildFingerprint", buildFingerprint)
                i.put("androidId", androidId); i.put("imei", imei)
                i.put("macWifi", macWifi); i.put("macBluetooth", macBluetooth)
                i.put("serial", serial)
                i.put("screenWidth", screenWidth); i.put("screenHeight", screenHeight)
                i.put("density", density.toDouble())
                i.put("locale", locale); i.put("timezone", timezone)
                i.put("simMcc", simMcc); i.put("simMnc", simMnc)
                i.put("simCarrier", simCarrier); i.put("gpu", gpu)
            }
            o.put("identity", i)
            arr.put(o)
        }
        file.writeText(arr.toString(2))
    }
}
