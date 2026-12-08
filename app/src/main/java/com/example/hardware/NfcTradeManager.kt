package com.example.hardware

import android.app.Activity
import android.content.Intent
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.os.Build
import android.util.Log
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.charset.StandardCharsets

private const val TAG = "NfcTradeManager"
private const val MIME_TYPE = "application/vnd.com.solanamobile.voicetrader"

data class NfcTradePayload(
    val action: String = "BUY",
    val targetMint: String,
    val symbol: String,
    val amountUsd: Double = 10.0,
    val senderWallet: String? = null
)

object ActiveNfcIntentHolder {
    @Volatile
    var stagedPayloadJson: String = ""
}

class NfcTradeManager(private val activity: Activity) {
    private val nfcAdapter: NfcAdapter? = NfcAdapter.getDefaultAdapter(activity)
    private val gson = Gson()

    private val _nfcStatus = MutableStateFlow(
        if (nfcAdapter == null) "NFC hardware not present on this device"
        else if (!nfcAdapter.isEnabled) "Enable NFC in Settings to Tap-to-Trade"
        else "Ready to tap phones to exchange trade intent."
    )
    val nfcStatus: StateFlow<String> = _nfcStatus.asStateFlow()

    val isNfcAvailable: Boolean get() = nfcAdapter != null

    fun setOutboundTradeIntent(payload: NfcTradePayload) {
        ActiveNfcIntentHolder.stagedPayloadJson = gson.toJson(payload)
        _nfcStatus.value = "Armed NFC intent: ${payload.action} $${payload.amountUsd} ${payload.symbol}"
    }

    fun enableReader(onPayloadReceived: (NfcTradePayload) -> Unit) {
        val adapter = nfcAdapter ?: return
        if (!adapter.isEnabled) {
            _nfcStatus.value = "NFC is turned off. Enable NFC to scan peer devices."
            return
        }
        adapter.enableReaderMode(
            activity,
            { tag: Tag ->
                handleTagDiscovered(tag, onPayloadReceived)
            },
            NfcAdapter.FLAG_READER_NFC_A or
                NfcAdapter.FLAG_READER_NFC_B or
                NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK,
            null
        )
        _nfcStatus.value = "NFC Tap-to-Trade active — hold phones back-to-back."
    }

    fun disableReader() {
        runCatching { nfcAdapter?.disableReaderMode(activity) }
    }

    fun handleNfcLaunchIntent(intent: Intent?, onPayloadReceived: (NfcTradePayload) -> Unit) {
        if (intent?.action != NfcAdapter.ACTION_NDEF_DISCOVERED) return
        val messages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES, NdefMessage::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES)
                ?.mapNotNull { it as? NdefMessage }
                ?.toTypedArray()
        } ?: return

        messages.firstOrNull()?.records?.forEach { record ->
            val json = String(record.payload, StandardCharsets.UTF_8)
            runCatching { gson.fromJson(json, NfcTradePayload::class.java) }
                .getOrNull()
                ?.let(onPayloadReceived)
        }
    }

    private fun handleTagDiscovered(tag: Tag, onPayloadReceived: (NfcTradePayload) -> Unit) {
        try {
            val ndef = Ndef.get(tag) ?: return
            ndef.connect()
            val message = ndef.ndefMessage
            if (message != null) {
                for (record in message.records) {
                    val json = String(record.payload, StandardCharsets.UTF_8)
                    val parsed = runCatching {
                        gson.fromJson(json, NfcTradePayload::class.java)
                    }.getOrNull()
                    if (parsed != null) {
                        _nfcStatus.value = "Received NFC trade intent: ${parsed.symbol}"
                        onPayloadReceived(parsed)
                        ndef.close()
                        return
                    }
                }
            }
            // If writable tag & we have an armed outbound payload, write it
            val outbound = ActiveNfcIntentHolder.stagedPayloadJson
            if (outbound.isNotBlank() && ndef.isWritable) {
                val record = NdefRecord.createMime(MIME_TYPE, outbound.toByteArray(StandardCharsets.UTF_8))
                ndef.writeNdefMessage(NdefMessage(arrayOf(record)))
                _nfcStatus.value = "Wrote trade intent to NFC tag."
            }
            ndef.close()
        } catch (e: Exception) {
            Log.w(TAG, "NFC tag read/write failed: ${e.message}")
        }
    }
}
