package com.mist.vm

data class Phone(
    val id: String,
    var name: String,
    var identity: DeviceIdentity,
    var userId: Int,
    var proxy: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
