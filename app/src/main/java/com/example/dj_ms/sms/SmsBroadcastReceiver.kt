package com.example.dj_ms.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

class SmsBroadcastReceiver(
    private val onMessageReceived: (sender: String, message: String) -> Unit
) : BroadcastReceiver() {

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
                    onMessageReceived(sender, text)
                }
            }
        }
    }
}
