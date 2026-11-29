package com.example.notifications

import com.example.ui.components.notifyRoomCredentialsReady
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class FirebattleMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        // Admin & joined match topic subscriptions are synced automatically in MainActivity.
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        if (Firebase.auth.currentUser == null) return

        val data = message.data
        val type = data["type"].orEmpty()

        when {
            type == "room_ready" -> {
                val matchId = data["matchId"].orEmpty()
                val title = data["title"].orEmpty()
                val game = data["game"].orEmpty()
                val matchTime = data["matchTime"].orEmpty()
                val roomId = data["roomId"].orEmpty()
                val roomPass = data["roomPass"].orEmpty()
                if (matchId.isNotBlank() && roomId.isNotBlank()) {
                    notifyRoomCredentialsReady(
                        context = applicationContext,
                        matchId = matchId,
                        title = title,
                        roomId = roomId,
                        roomPass = roomPass,
                        game = game,
                        matchTime = matchTime
                    )
                }
            }

            type == "deposit_request" || data.containsKey("depositId") -> {
                if (!AdminNotificationHelper.isAdminDevice(applicationContext)) return
                val depositId = data["depositId"].orEmpty()
                val ign = data["ign"].orEmpty().ifBlank { "Player" }
                val phone = data["phone"].orEmpty()
                val amount = data["amount"]?.toLongOrNull() ?: 0L
                val utr = data["utr"].orEmpty()
                if (amount > 0L) {
                    AdminNotificationHelper.showDepositAlert(
                        context = applicationContext,
                        depositId = depositId,
                        ign = ign,
                        phone = phone,
                        amount = amount,
                        utr = utr
                    )
                }
            }
        }
    }
}
