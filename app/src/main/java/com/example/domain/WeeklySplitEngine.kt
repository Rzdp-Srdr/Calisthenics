package com.example.domain

import org.json.JSONObject
import java.util.Calendar

enum class WeekdaySlot(
    val id: String,
    val shortLabel: String,
    val fullLabel: String,
    val calendarDayOfWeek: Int
) {
    MON("MON", "Mon", "Monday", Calendar.MONDAY),
    TUE("TUE", "Tue", "Tuesday", Calendar.TUESDAY),
    WED("WED", "Wed", "Wednesday", Calendar.WEDNESDAY),
    THU("THU", "Thu", "Thursday", Calendar.THURSDAY),
    FRI("FRI", "Fri", "Friday", Calendar.FRIDAY),
    SAT("SAT", "Sat", "Saturday", Calendar.SATURDAY),
    SUN("SUN", "Sun", "Sunday", Calendar.SUNDAY);

    companion object {
        fun today(): WeekdaySlot {
            val dow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
            return entries.firstOrNull { it.calendarDayOfWeek == dow } ?: MON
        }

        fun fromId(raw: String): WeekdaySlot? =
            entries.firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) }
    }
}

enum class BodyPartFocus(
    val id: String,
    val label: String,
    val shortLabel: String,
    val workoutFocus: WorkoutFocus
) {
    ARMS("ARMS", "Arms (Biceps & Triceps)", "Arms", WorkoutFocus.ARMS_DAY),
    CHEST_PUSH("CHEST_PUSH", "Chest & Push", "Push", WorkoutFocus.PUSH_DAY),
    BACK_PULL("BACK_PULL", "Back & Pull", "Back", WorkoutFocus.PULL_DAY),
    LEGS("LEGS", "Legs & Glutes", "Legs", WorkoutFocus.LEG_DAY),
    SHOULDERS_HANDSTAND("SHOULDERS_HANDSTAND", "Shoulders & Handstand", "Shoulders", WorkoutFocus.HANDSTAND_DAY),
    CORE("CORE", "Core & Abs", "Core", WorkoutFocus.CORE_DAY),
    FULL_BODY("FULL_BODY", "Full Body", "Full Body", WorkoutFocus.FULL_BODY_DAY),
    REST("REST", "Active Recovery / Rest", "Rest", WorkoutFocus.REST_DAY);

    companion object {
        fun fromId(raw: String?): BodyPartFocus =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: FULL_BODY
    }
}

object WeeklySplitEngine {

    fun defaultSchedule(): Map<WeekdaySlot, BodyPartFocus> = linkedMapOf(
        WeekdaySlot.MON to BodyPartFocus.CHEST_PUSH,
        WeekdaySlot.TUE to BodyPartFocus.BACK_PULL,
        WeekdaySlot.WED to BodyPartFocus.LEGS,
        WeekdaySlot.THU to BodyPartFocus.ARMS,
        WeekdaySlot.FRI to BodyPartFocus.SHOULDERS_HANDSTAND,
        WeekdaySlot.SAT to BodyPartFocus.FULL_BODY,
        WeekdaySlot.SUN to BodyPartFocus.REST
    )

    fun parseSchedule(rawJson: String?): Map<WeekdaySlot, BodyPartFocus> {
        val base = defaultSchedule().toMutableMap()
        if (rawJson.isNullOrBlank()) return base
        return try {
            val obj = JSONObject(rawJson)
            WeekdaySlot.entries.forEach { day ->
                if (obj.has(day.id)) {
                    base[day] = BodyPartFocus.fromId(obj.optString(day.id))
                }
            }
            base
        } catch (_: Exception) {
            base
        }
    }

    fun serializeSchedule(schedule: Map<WeekdaySlot, BodyPartFocus>): String {
        val obj = JSONObject()
        WeekdaySlot.entries.forEach { day ->
            obj.put(day.id, (schedule[day] ?: defaultSchedule()[day] ?: BodyPartFocus.FULL_BODY).id)
        }
        return obj.toString()
    }

    fun focusForDay(schedule: Map<WeekdaySlot, BodyPartFocus>, day: WeekdaySlot = WeekdaySlot.today()): BodyPartFocus {
        return schedule[day] ?: defaultSchedule()[day] ?: BodyPartFocus.FULL_BODY
    }
}
