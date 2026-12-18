package com.example.dj_ms.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class SmsBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            if (parts.isEmpty()) return

            // Group multipart SMS segments by sender so long messages stay intact
            val grouped = linkedMapOf<String, StringBuilder>()
            for (sms in parts) {
                val sender = sms.originatingAddress ?: "Unknown"
                val body = sms.messageBody ?: ""
                grouped.getOrPut(sender) { StringBuilder() }.append(body)
            }

            grouped.forEach { (sender, fullBody) ->
                val text = fullBody.toString().trim()
                if (text.isNotEmpty()) {
                    _smsFlow.tryEmit(sender to text)
                }
            }
        }
    }

    companion object {
        private val _smsFlow = MutableSharedFlow<Pair<String, String>>(extraBufferCapacity = 64)
        val smsFlow: SharedFlow<Pair<String, String>> = _smsFlow.asSharedFlow()
    }
}
