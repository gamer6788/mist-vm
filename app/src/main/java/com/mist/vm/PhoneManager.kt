package com.mist.vm

import android.content.Context
import com.lody.virtual.client.core.VirtualCore
import java.util.UUID

class PhoneManager(context: Context) {
    private val store = PhoneStore(context)
    private val phones: MutableList<Phone> = store.load()

    fun list(): List<Phone> = phones

    fun create(name: String, identity: DeviceIdentity): Phone {
        identity.validate()
        val nextUserId = (phones.maxOfOrNull { it.userId } ?: 0) + 1
        val phone = Phone(UUID.randomUUID().toString(), name, identity, nextUserId)
        try { VirtualCore.get().createNewUser(nextUserId) } catch (_: Throwable) {}
        phones.add(phone)
        store.save(phones)
        return phone
    }

    fun update(phone: Phone) {
        val idx = phones.indexOfFirst { it.id == phone.id }
        if (idx >= 0) phones[idx] = phone
        store.save(phones)
    }

    fun delete(phone: Phone) {
        phones.removeAll { it.id == phone.id }
        try { VirtualCore.get().deleteUser(phone.userId) } catch (_: Throwable) {}
        store.save(phones)
    }

    fun clone(phone: Phone): Phone {
        val fresh = phone.identity.copy(
            androidId = DeviceIdentity.randomHex(16),
            imei = DeviceIdentity.randomImei(),
            macWifi = DeviceIdentity.randomMac(),
            macBluetooth = DeviceIdentity.randomMac(),
            serial = DeviceIdentity.randomHex(8).uppercase(),
            buildFingerprint = ""
        )
        return create("${phone.name} clone", fresh)
    }
}
