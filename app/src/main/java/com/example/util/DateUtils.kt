package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object DateUtils {
    private val isoFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val prettyDateTimeFormatter = SimpleDateFormat("EEE, d MMM yyyy • hh:mm a", Locale.US)
    private val shortDateFormatter = SimpleDateFormat("d MMM", Locale.US)

    fun todayIso(): String = synchronized(isoFormatter) {
        isoFormatter.format(Date())
    }

    fun formatCurrentDateTime(): String = synchronized(prettyDateTimeFormatter) {
        prettyDateTimeFormatter.format(Date())
    }

    fun formatShortDate(iso: String): String {
        val date = parseIso(iso) ?: return iso
        return synchronized(shortDateFormatter) {
            shortDateFormatter.format(date)
        }
    }

    fun parseIso(iso: String): Date? = try {
        synchronized(isoFormatter) { isoFormatter.parse(iso) }
    } catch (_: Exception) {
        null
    }

    fun addDaysIso(startIso: String, offsetDays: Int): String {
        val start = parseIso(startIso) ?: Date()
        val cal = Calendar.getInstance().apply {
            time = start
            add(Calendar.DAY_OF_YEAR, offsetDays)
        }
        return synchronized(isoFormatter) { isoFormatter.format(cal.time) }
    }

    fun daysBetween(startIso: String, endIso: String): Int {
        val start = parseIso(startIso) ?: return 0
        val end = parseIso(endIso) ?: return 0
        val diffMs = end.time - start.time
        return TimeUnit.MILLISECONDS.toDays(diffMs).toInt()
    }

    fun computeSleepMinutes(bedHour: Int, bedMin: Int, wakeHour: Int, wakeMin: Int): Int {
        val bedTotal = bedHour * 60 + bedMin
        val wakeTotal = wakeHour * 60 + wakeMin
        return if (wakeTotal >= bedTotal) {
            wakeTotal - bedTotal
        } else {
            (24 * 60 - bedTotal) + wakeTotal
        }
    }

    fun formatDurationMinutes(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return "${h}h ${m}m"
    }

    fun formatTimerSeconds(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val m = safe / 60
        val s = safe % 60
        return String.format(Locale.US, "%02d:%02d", m, s)
    }

    fun lastNDatesIso(n: Int): List<String> {
        val today = todayIso()
        return (-(n - 1)..0).map { addDaysIso(today, it) }
    }
}
