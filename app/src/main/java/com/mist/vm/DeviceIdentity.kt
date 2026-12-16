package com.mist.vm

data class DeviceIdentity(
    var brand: String = "Xiaomi",
    var model: String = "22101316G",
    var manufacturer: String = "Xiaomi",
    var androidVersion: String = "13",
    var sdk: Int = 33,
    var buildFingerprint: String = "",
    var androidId: String = "",
    var imei: String = "",
    var macWifi: String = "",
    var macBluetooth: String = "",
    var serial: String = "",
    var screenWidth: Int = 1080,
    var screenHeight: Int = 2400,
    var density: Float = 2.75f,
    var locale: String = "en-NG",
    var timezone: String = "Africa/Lagos",
    var simMcc: String = "621",
    var simMnc: String = "20",
    var simCarrier: String = "MTN",
    var gpu: String = "Adreno 730"
) {
    fun validate() {
        if (buildFingerprint.isBlank())
            buildFingerprint = "$brand/$model/$model:$androidVersion/TP1A.220624.014/1:user/release-keys"
        if (androidId.isBlank()) androidId = randomHex(16)
        if (imei.isBlank()) imei = randomImei()
        if (macWifi.isBlank()) macWifi = randomMac()
        if (macBluetooth.isBlank()) macBluetooth = randomMac()
        if (serial.isBlank()) serial = randomHex(8).uppercase()
    }

    companion object {
        private const val HEX = "0123456789abcdef"
        fun randomHex(len: Int): String = buildString { repeat(len) { append(HEX[(0..15).random()]) } }
        fun randomMac(): String = (0..5).joinToString(":") { randomHex(2) }

        fun randomImei(): String {
            val base = buildString { repeat(14) { append((0..9).random()) } }
            return base + luhnDigit(base)
        }

        private fun luhnDigit(base: String): Int {
            var sum = 0
            base.reversed().forEachIndexed { idx, ch ->
                var d = ch - '0'
                if (idx % 2 == 0) { d *= 2; if (d > 9) d -= 9 }
                sum += d
            }
            return (10 - (sum % 10)) % 10
        }
    }
}
