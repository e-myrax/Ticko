package com.example.service

import android.nfc.cardemulation.HostApduService
import android.os.Bundle
import com.example.hardware.ActiveNfcIntentHolder
import java.nio.charset.StandardCharsets

/**
 * Host Card Emulation (HCE) service for sharing staged Solana trade intents
 * between two Solana Seeker devices over 13.56 MHz NFC.
 */
class SeekerNfcHceService : HostApduService() {

    private val selectApduPrefix = byteArrayOf(0x00, 0xA4.toByte(), 0x04, 0x00)
    private val statusOk = byteArrayOf(0x90.toByte(), 0x00)
    private val statusUnknown = byteArrayOf(0x6F, 0x00)

    override fun processCommandApdu(commandApdu: ByteArray?, extras: Bundle?): ByteArray {
        if (commandApdu == null || commandApdu.size < 4) return statusUnknown
        val isSelect = commandApdu.take(4).toByteArray().contentEquals(selectApduPrefix)
        if (!isSelect) return statusUnknown

        val json = ActiveNfcIntentHolder.stagedPayloadJson
        if (json.isBlank()) return statusOk

        val payloadBytes = json.toByteArray(StandardCharsets.UTF_8)
        return payloadBytes + statusOk
    }

    override fun onDeactivated(reason: Int) {}
}
