package com.example.data.model

import android.content.Context
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class AutoMatchSchedule(
    val enabled: Boolean = false,
    val game: String = GameTitle.FREE_FIRE_MAX.label,
    val matchMode: String = MatchMode.CUSTOM.label,
    val teamFormat: String = TeamFormat.FULL_MAP.label,
    val titlePrefix: String = "FF Custom",
    val mapName: String = "Bermuda",
    val entry: Long = 20L,
    val perKill: Long = 10L,
    val prize: Long = 650L,
    val slots: Long = 48L,
    val intervalMinutes: Int = 30,
    val startMinutesOfDay: Int = 10 * 60,
    val endMinutesOfDay: Int = 22 * 60,
    val daysAhead: Int = 2,
    val autoCleanExpired: Boolean = true,
    val rules: String = defaultRulesForGame(GameTitle.FREE_FIRE_MAX.label)
) {
    fun normalized(): AutoMatchSchedule {
        val cleanInterval = intervalMinutes.coerceIn(15, 180)
        val cleanStart = startMinutesOfDay.coerceIn(0, 23 * 60 + 30)
        val cleanEnd = endMinutesOfDay.coerceIn(cleanStart, 23 * 60 + 45)
        val cleanDays = daysAhead.coerceIn(1, 3)
        val clampedSlots = slots.coerceIn(2L, 200L)
        val resolvedGame = GameTitle.fromRaw(game).label
        val resolvedMode = MatchMode.fromRaw(matchMode).label
        val resolvedFormat = when (clampedSlots) {
            2L -> TeamFormat.ONE_VS_ONE.label
            4L -> TeamFormat.TWO_VS_TWO.label
            6L -> TeamFormat.THREE_VS_THREE.label
            8L -> TeamFormat.FOUR_VS_FOUR.label
            else -> if (clampedSlots >= 12L) TeamFormat.FULL_MAP.label else TeamFormat.fromRaw(teamFormat).label
        }
        return copy(
            game = resolvedGame,
            matchMode = resolvedMode,
            teamFormat = resolvedFormat,
            titlePrefix = titlePrefix.trim().ifBlank { "FF Custom" }.take(55),
            mapName = mapName.trim().ifBlank { "Bermuda" }.take(40),
            entry = entry.coerceIn(0L, 100_000L),
            perKill = perKill.coerceIn(0L, 100_000L),
            prize = prize.coerceIn(0L, 10_000_000L),
            slots = clampedSlots,
            intervalMinutes = cleanInterval,
            startMinutesOfDay = cleanStart,
            endMinutesOfDay = cleanEnd,
            daysAhead = cleanDays,
            rules = rules.trim().take(500).ifBlank { defaultRulesForGame(resolvedGame) }
        )
    }

    fun slotsPerDay(): Int {
        val norm = normalized()
        return ((norm.endMinutesOfDay - norm.startMinutesOfDay) / norm.intervalMinutes) + 1
    }

    fun scheduleSlug(): String {
        val gamePart = if (GameTitle.fromRaw(game) == GameTitle.BGMI) "bgmi" else "ff"
        val modePart = when (MatchMode.fromRaw(matchMode)) {
            MatchMode.CUSTOM -> "cus"
            MatchMode.CLASH_SQUAD -> "cs"
            MatchMode.LONE_WOLF -> "lw"
        }
        val fmtPart = when (TeamFormat.fromRaw(teamFormat)) {
            TeamFormat.ONE_VS_ONE -> "1v1"
            TeamFormat.TWO_VS_TWO -> "2v2"
            TeamFormat.THREE_VS_THREE -> "3v3"
            TeamFormat.FOUR_VS_FOUR -> "4v4"
            TeamFormat.FULL_MAP -> "full"
        }
        return "${gamePart}_${modePart}_${fmtPart}"
    }

    fun computeScheduledSlots(nowMillis: Long = System.currentTimeMillis()): List<ScheduledSlotSpec> {
        val norm = normalized()
        val slug = norm.scheduleSlug()
        val idDateFmt = SimpleDateFormat("yyyyMMdd", Locale.US)
        val displayDateFmt = SimpleDateFormat("dd MMM", Locale.ENGLISH)
        val results = mutableListOf<ScheduledSlotSpec>()

        val baseCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        for (dayOffset in 0 until norm.daysAhead) {
            val dayCal = (baseCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, dayOffset)
            }
            val dateKey = idDateFmt.format(dayCal.time)
            val dateLabel = displayDateFmt.format(dayCal.time)

            var minuteOfDay = norm.startMinutesOfDay
            while (minuteOfDay <= norm.endMinutesOfDay) {
                val hour = minuteOfDay / 60
                val minute = minuteOfDay % 60
                val slotCal = (dayCal.clone() as Calendar).apply {
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val slotMillis = slotCal.timeInMillis
                if (slotMillis >= nowMillis) {
                    val hhmm = String.format(Locale.US, "%02d%02d", hour, minute)
                    val timeLabel = formatMinutesOfDay(minuteOfDay)
                    val docId = "auto_${slug}_${dateKey}_$hhmm"
                    val title = "${norm.titlePrefix} • $timeLabel".take(80)
                    val matchTime = "$dateLabel • $timeLabel".take(50)
                    results += ScheduledSlotSpec(
                        docId = docId,
                        title = title,
                        matchTime = matchTime,
                        scheduledAtMillis = slotMillis
                    )
                }
                minuteOfDay += norm.intervalMinutes
            }
        }
        return results
    }
}

data class ScheduledSlotSpec(
    val docId: String,
    val title: String,
    val matchTime: String,
    val scheduledAtMillis: Long
)

data class AutoSyncResult(
    val createdCount: Int,
    val updatedCount: Int,
    val cleanedCount: Int
)

private val AUTO_SLOT_ID_REGEX = Regex("""^auto_[a-z0-9_]+_(\d{4})(\d{2})(\d{2})_(\d{2})(\d{2})$""")

fun parseAutoSlotScheduledMillis(matchId: String): Long? {
    val match = AUTO_SLOT_ID_REGEX.matchEntire(matchId.trim()) ?: return null
    val year = match.groupValues[1].toIntOrNull() ?: return null
    val month = match.groupValues[2].toIntOrNull() ?: return null
    val day = match.groupValues[3].toIntOrNull() ?: return null
    val hour = match.groupValues[4].toIntOrNull() ?: return null
    val minute = match.groupValues[5].toIntOrNull() ?: return null
    if (month !in 1..12 || day !in 1..31 || hour !in 0..23 || minute !in 0..59) return null
    return Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month - 1)
        set(Calendar.DAY_OF_MONTH, day)
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

fun formatMinutesOfDay(totalMinutes: Int): String {
    val clamped = totalMinutes.coerceIn(0, 23 * 60 + 59)
    val hour24 = clamped / 60
    val minute = clamped % 60
    val amPm = if (hour24 < 12) "AM" else "PM"
    val hour12 = when (val h = hour24 % 12) {
        0 -> 12
        else -> h
    }
    return String.format(Locale.US, "%d:%02d %s", hour12, minute, amPm)
}

object AutoScheduleStore {
    private const val PREFS_NAME = "firebattle_auto_schedule"
    private const val KEY_CONFIG_JSON = "config_json"
    private const val KEY_SUPPRESSED_IDS = "suppressed_slot_ids"

    fun load(context: Context): AutoMatchSchedule {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CONFIG_JSON, null).orEmpty()
        if (raw.isBlank()) return AutoMatchSchedule()
        return runCatching {
            val obj = JSONObject(raw)
            val fallbackGame = obj.optString("game", GameTitle.FREE_FIRE_MAX.label)
            AutoMatchSchedule(
                enabled = obj.optBoolean("enabled", false),
                game = fallbackGame,
                matchMode = obj.optString("matchMode", MatchMode.CUSTOM.label),
                teamFormat = obj.optString("teamFormat", TeamFormat.FULL_MAP.label),
                titlePrefix = obj.optString("titlePrefix", "FF Custom"),
                mapName = obj.optString("mapName", "Bermuda"),
                entry = obj.optLong("entry", 20L),
                perKill = obj.optLong("perKill", 10L),
                prize = obj.optLong("prize", 650L),
                slots = obj.optLong("slots", 48L),
                intervalMinutes = obj.optInt("intervalMinutes", 30),
                startMinutesOfDay = obj.optInt("startMinutesOfDay", 10 * 60),
                endMinutesOfDay = obj.optInt("endMinutesOfDay", 22 * 60),
                daysAhead = obj.optInt("daysAhead", 2),
                autoCleanExpired = obj.optBoolean("autoCleanExpired", true),
                rules = obj.optString("rules", defaultRulesForGame(fallbackGame))
            ).normalized()
        }.getOrDefault(AutoMatchSchedule())
    }

    fun save(context: Context, schedule: AutoMatchSchedule): AutoMatchSchedule {
        val normalized = schedule.normalized()
        val obj = JSONObject().apply {
            put("enabled", normalized.enabled)
            put("game", normalized.game)
            put("matchMode", normalized.matchMode)
            put("teamFormat", normalized.teamFormat)
            put("titlePrefix", normalized.titlePrefix)
            put("mapName", normalized.mapName)
            put("entry", normalized.entry)
            put("perKill", normalized.perKill)
            put("prize", normalized.prize)
            put("slots", normalized.slots)
            put("intervalMinutes", normalized.intervalMinutes)
            put("startMinutesOfDay", normalized.startMinutesOfDay)
            put("endMinutesOfDay", normalized.endMinutesOfDay)
            put("daysAhead", normalized.daysAhead)
            put("autoCleanExpired", normalized.autoCleanExpired)
            put("rules", normalized.rules)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CONFIG_JSON, obj.toString())
            .apply()
        return normalized
    }

    fun getSuppressedIds(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_SUPPRESSED_IDS, emptySet()).orEmpty().toSet()
    }

    fun markSlotDeleted(context: Context, matchId: String) {
        if (!matchId.startsWith("auto_")) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KEY_SUPPRESSED_IDS, emptySet()).orEmpty().toMutableList()
        if (matchId !in current) {
            current.add(matchId)
        }
        val trimmed = current.takeLast(250).toSet()
        prefs.edit().putStringSet(KEY_SUPPRESSED_IDS, trimmed).apply()
    }

    fun clearSuppressedIds(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_SUPPRESSED_IDS)
            .apply()
    }
}
