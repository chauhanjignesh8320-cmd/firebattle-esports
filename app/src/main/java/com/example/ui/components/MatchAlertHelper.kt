package com.example.ui.components

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.LudoRoom
import com.example.data.model.MatchMode
import com.example.data.model.TeamFormat
import com.example.data.model.TournamentMatch
import com.example.data.model.buildReferralInviteLink

private const val ROOM_ALERTS_CHANNEL_ID = "firebattle_room_alerts"
private const val PREFS_ROOM_ALERTS = "firebattle_room_alerts"
private const val KEY_NOTIFIED_ROOM_KEYS = "notified_room_keys"
private const val PREFS_APP = "firebattle_prefs"
private const val KEY_IMPORTANT_NOTICE = "important_notice_enabled"
const val EXTRA_OPEN_ROOM_ALERTS = "open_room_alerts"
const val EXTRA_ROOM_MATCH_ID = "room_match_id"

fun matchRoomTopic(matchId: String): String {
    val cleanId = matchId.trim().filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(120)
    return "match_$cleanId"
}

fun hasInternetConnection(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return true
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

fun hasNotificationPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return false
    }
    return NotificationManagerCompat.from(context).areNotificationsEnabled()
}

fun isImportantNoticeEnabled(context: Context): Boolean {
    return context.applicationContext
        .getSharedPreferences(PREFS_APP, Context.MODE_PRIVATE)
        .getBoolean(KEY_IMPORTANT_NOTICE, true)
}

fun ensureRoomAlertChannel(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ?: return
    val existing = manager.getNotificationChannel(ROOM_ALERTS_CHANNEL_ID)
    if (existing != null && existing.importance >= NotificationManager.IMPORTANCE_HIGH) return

    val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    val audioAttrs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    val channel = NotificationChannel(
        ROOM_ALERTS_CHANNEL_ID,
        "Match Room Alerts",
        NotificationManager.IMPORTANCE_HIGH
    ).apply {
        description = "Instant alerts whenever Room ID and Password are live for your joined matches."
        enableLights(true)
        enableVibration(true)
        vibrationPattern = longArrayOf(0L, 250L, 120L, 250L)
        setSound(soundUri, audioAttrs)
    }
    manager.createNotificationChannel(channel)
}

private fun roomAlertDedupKey(matchId: String, roomId: String, roomPass: String): String {
    return "${matchId.trim()}|${roomId.trim()}|${roomPass.trim()}"
}

fun markRoomAlertsSeenQuietly(context: Context, matches: Collection<TournamentMatch>) {
    val keys = matches.mapNotNull { match ->
        if (match.id.isBlank() || match.roomId.isBlank()) null
        else roomAlertDedupKey(match.id, match.roomId, match.roomPass)
    }
    if (keys.isEmpty()) return
    val prefs = context.applicationContext.getSharedPreferences(PREFS_ROOM_ALERTS, Context.MODE_PRIVATE)
    val current = prefs.getStringSet(KEY_NOTIFIED_ROOM_KEYS, emptySet()).orEmpty().toMutableList()
    var changed = false
    for (k in keys) {
        if (k !in current) {
            current.add(k)
            changed = true
        }
    }
    if (changed) {
        prefs.edit()
            .putStringSet(KEY_NOTIFIED_ROOM_KEYS, current.takeLast(100).toSet())
            .apply()
    }
}

private fun tryClaimRoomAlert(context: Context, key: String): Boolean {
    if (key.isBlank()) return true
    val prefs = context.applicationContext.getSharedPreferences(PREFS_ROOM_ALERTS, Context.MODE_PRIVATE)
    val existing = prefs.getStringSet(KEY_NOTIFIED_ROOM_KEYS, emptySet()).orEmpty()
    if (key in existing) return false
    val updated = (existing.toList() + key).takeLast(100).toSet()
    prefs.edit().putStringSet(KEY_NOTIFIED_ROOM_KEYS, updated).apply()
    return true
}

fun notifyRoomCredentialsReady(context: Context, match: TournamentMatch): Boolean {
    return notifyRoomCredentialsReady(
        context = context,
        matchId = match.id,
        title = match.title,
        roomId = match.roomId,
        roomPass = match.roomPass,
        game = match.game,
        matchTime = match.matchTime
    )
}

fun notifyRoomCredentialsReady(
    context: Context,
    matchId: String,
    title: String,
    roomId: String,
    roomPass: String,
    game: String = "",
    matchTime: String = ""
): Boolean {
    val appContext = context.applicationContext
    val cleanRoomId = roomId.trim()
    if (matchId.isBlank() || cleanRoomId.isBlank()) return false
    if (!isImportantNoticeEnabled(appContext)) return false
    ensureRoomAlertChannel(appContext)
    if (!hasNotificationPermission(appContext)) return false

    val cleanPass = roomPass.trim()
    val dedupKey = roomAlertDedupKey(matchId, cleanRoomId, cleanPass)
    if (!tryClaimRoomAlert(appContext, dedupKey)) return false

    val passLabel = cleanPass.ifBlank { "No Password" }
    val cleanTitle = title.trim().ifBlank { "Tournament Match" }
    val metaLine = listOf(game.trim(), matchTime.trim()).filter { it.isNotBlank() }.joinToString(" • ")
    val shortText = "Room ID: $cleanRoomId • Pass: $passLabel"
    val fullBody = buildString {
        append("Room ID: $cleanRoomId • Pass: $passLabel")
        if (metaLine.isNotBlank()) {
            append("\n$metaLine")
        }
        append("\nTap to open Firebattle & join your match!")
    }

    val openIntent = Intent(appContext, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(EXTRA_OPEN_ROOM_ALERTS, true)
        putExtra(EXTRA_ROOM_MATCH_ID, matchId)
    }
    val requestCode = 5000 + (matchId.hashCode() and 0x0FFF_FFFF)
    val pendingIntent = PendingIntent.getActivity(
        appContext,
        requestCode,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notification = NotificationCompat.Builder(appContext, ROOM_ALERTS_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification_alert)
        .setContentTitle("🔑 Room Live: $cleanTitle")
        .setContentText(shortText)
        .setStyle(NotificationCompat.BigTextStyle().bigText(fullBody))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_MESSAGE)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    return try {
        NotificationManagerCompat.from(appContext).notify(requestCode, notification)
        true
    } catch (_: SecurityException) {
        false
    }
}

fun notifyLudoBoardReady(
    context: Context,
    room: LudoRoom,
    title: String,
    message: String
) {
    val appContext = context.applicationContext
    if (!isImportantNoticeEnabled(appContext)) return
    if (!hasNotificationPermission(appContext)) return
    if (room.id.isBlank()) return

    ensureRoomAlertChannel(appContext)

    val openIntent = Intent(appContext, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    val pendingIntent = PendingIntent.getActivity(
        appContext,
        ("ludo_${room.id}").hashCode(),
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notification = NotificationCompat.Builder(appContext, ROOM_ALERTS_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification_alert)
        .setContentTitle(title)
        .setContentText(message)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_MESSAGE)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    runCatching {
        NotificationManagerCompat.from(appContext).notify(("ludo_${room.id}").hashCode(), notification)
    }
}

fun buildMatchShareText(
    match: TournamentMatch,
    settings: AppSettings,
    referralCode: String
): String {
    val modeLabel = MatchMode.fromRaw(match.matchMode).label
    val formatLabel = TeamFormat.fromRaw(match.teamFormat).label
    val downloadUrl = buildReferralInviteLink(settings.appDownloadUrl, referralCode)
    val entryLabel = if (match.entry == 0L) "FREE (₹0)" else "₹${match.entry}"
    val refLine = if (referralCode.isNotBlank()) {
        "\nReferral Code: $referralCode"
    } else ""
    return "Join my Firebattle ${match.game} match!\n" +
        "${match.title} ($modeLabel • $formatLabel)\n" +
        "Time: ${match.matchTime} | Map: ${match.mapName}\n" +
        "Entry: $entryLabel | Prize Pool: ₹${match.prize} | Slots: ${match.joinedCount}/${match.slots}\n" +
        "Download / Open App: $downloadUrl" +
        refLine
}
