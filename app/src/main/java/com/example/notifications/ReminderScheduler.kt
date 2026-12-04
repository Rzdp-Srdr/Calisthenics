package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferences
import com.example.data.local.PreferencesStore
import com.example.util.DateUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val type = intent?.getStringExtra(EXTRA_REMINDER_TYPE) ?: "workout"
        if (!ReminderScheduler.hasNotificationPermission(context)) {
            Log.w(TAG, "Skipping notification ($type): POST_NOTIFICATIONS not granted.")
            return
        }

        if (type == TYPE_MISSED_WORKOUT) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val appCtx = context.applicationContext
                    val prefsStore = PreferencesStore(appCtx)
                    val prefs = prefsStore.getSnapshot()
                    if (!prefs.missedWorkoutAlertEnabled) return@launch

                    val uid = try {
                        Firebase.auth.currentUser?.uid ?: prefs.lastActiveUserId
                    } catch (_: Exception) {
                        prefs.lastActiveUserId
                    }

                    val todayIso = DateUtils.todayIso()
                    val dao = AppDatabase.getInstance(appCtx).lifestyleDao()

                    val workoutCount = if (uid.isNotBlank()) {
                        dao.countWorkoutsForDate(uid, todayIso)
                    } else {
                        dao.countAnyUserWorkoutsForDate(todayIso)
                    }

                    val todayCal = if (uid.isNotBlank()) {
                        dao.getCalendarDayForDate(uid, todayIso)
                    } else {
                        dao.getAnyCalendarDayForDate(todayIso)
                    }

                    val cachedProfile = if (uid.isNotBlank()) prefsStore.getCachedUserProfile(uid) else null
                    val isPaused = cachedProfile?.programPaused == true
                    val isRestOrDone = todayCal?.status == "REST" || todayCal?.status == "COMPLETED" || todayCal?.status == "PAUSED"

                    if (workoutCount == 0 && !isRestOrDone && !isPaused) {
                        postNotification(
                            context = appCtx,
                            type = TYPE_MISSED_WORKOUT,
                            title = "Missed Workout Today",
                            body = "You didn't do a workout today. Start a quick 10-minute session or warm-up to keep your streak alive!",
                            openWorkout = true
                        )
                    } else {
                        Log.d(TAG, "Missed-workout check skipped (workouts=$workoutCount, status=${todayCal?.status}, paused=$isPaused)")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Missed-workout check failed", e)
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }

        val (title, body) = when (type) {
            "water" -> "Hydration Reminder" to "Take a sip of water to stay on track with your daily hydration goal."
            "sleep" -> "Wind Down for Sleep" to "Time to prepare for quality restorative sleep."
            "study" -> "Study Focus Block" to "Ready for a focused Pomodoro study session?"
            "meditation" -> "Mindful Breathing" to "Take 3 minutes to center your breathing before or after training."
            "rest" -> "Rest & Recovery Check-in" to "Gentle mobility and rest rebuild tendons and strength."
            else -> "Calisthenics Training Reminder" to "Your daily training session is ready whenever you are!"
        }
        postNotification(context.applicationContext, type, title, body, openWorkout = type == "workout")
    }

    private fun postNotification(
        context: Context,
        type: String,
        title: String,
        body: String,
        openWorkout: Boolean
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel(manager)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (openWorkout) putExtra(EXTRA_OPEN_WORKOUT, true)
        }
        val pi = PendingIntent.getActivity(
            context,
            type.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        try {
            manager.notify(type.hashCode(), notification)
        } catch (se: SecurityException) {
            Log.w(TAG, "Notification post denied", se)
        }
    }

    companion object {
        private const val TAG = "ReminderReceiver"
        const val CHANNEL_ID = "calisthenics_reminders"
        const val EXTRA_REMINDER_TYPE = "reminder_type"
        const val EXTRA_OPEN_WORKOUT = "open_workout_session"
        const val TYPE_MISSED_WORKOUT = "missed_workout"

        fun ensureChannel(manager: NotificationManager) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "Training & Lifestyle Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Daily workout, missed-session check, hydration, sleep, and focus alerts"
                }
                manager.createNotificationChannel(ch)
            }
        }
    }
}

class BootReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val prefs = PreferencesStore(context.applicationContext).getSnapshot()
                    ReminderScheduler.scheduleAllFromPreferences(context.applicationContext, prefs)
                } finally {
                    pending.finish()
                }
            }
        }
    }
}

object ReminderScheduler {

    fun ensureChannelCreated(context: Context) {
        val manager = context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ReminderReceiver.ensureChannel(manager)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun scheduleAllFromPreferences(context: Context, prefs: AppPreferences) {
        ensureChannelCreated(context)
        setReminder(context, "workout", prefs.reminderWorkout)
        setReminder(context, "water", prefs.reminderWater)
        setReminder(context, "sleep", prefs.reminderSleep)
        setReminder(context, "study", prefs.reminderStudy)
        setReminder(context, "meditation", prefs.reminderMeditation)
        setReminder(context, "rest", prefs.reminderRest)
        scheduleMissedWorkoutCheck(
            context = context,
            enabled = prefs.missedWorkoutAlertEnabled,
            hour = prefs.missedWorkoutHour,
            minute = prefs.missedWorkoutMinute
        )
    }

    fun scheduleMissedWorkoutCheck(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        scheduleAtTime(
            context = context,
            type = ReminderReceiver.TYPE_MISSED_WORKOUT,
            enabled = enabled,
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59)
        )
    }

    fun setReminder(context: Context, type: String, enabled: Boolean) {
        val (hour, min) = when (type) {
            "water" -> 11 to 0
            "study" -> 16 to 0
            "meditation" -> 7 to 30
            "sleep" -> 22 to 0
            "rest" -> 19 to 0
            else -> 18 to 0
        }
        scheduleAtTime(context, type, enabled, hour, min)
    }

    private fun scheduleAtTime(
        context: Context,
        type: String,
        enabled: Boolean,
        hour: Int,
        minute: Int
    ) {
        val appCtx = context.applicationContext
        ensureChannelCreated(appCtx)
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(appCtx, ReminderReceiver::class.java)
            .putExtra(ReminderReceiver.EXTRA_REMINDER_TYPE, type)
        val pi = PendingIntent.getBroadcast(
            appCtx,
            type.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!enabled) {
            am.cancel(pi)
            return
        }

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!after(Calendar.getInstance())) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        am.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pi
        )
    }

    const val EXTRA_OPEN_ARENA = "open_leaderboard_arena"

    fun postFriendRequestNotification(
        context: Context,
        fromName: String,
        fromUsername: String
    ) {
        val appCtx = context.applicationContext
        if (!hasNotificationPermission(appCtx)) return
        val manager = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ReminderReceiver.ensureChannel(manager)

        val openIntent = Intent(appCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ARENA, true)
        }
        val pi = PendingIntent.getActivity(
            appCtx,
            9021,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = if (fromUsername.isNotBlank()) {
            "$fromName ($fromUsername) sent you a friend request. Tap to view in Leaderboard."
        } else {
            "$fromName sent you a friend request. Tap to view in Leaderboard."
        }

        val notification = NotificationCompat.Builder(appCtx, ReminderReceiver.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("New Friend Request!")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        try {
            manager.notify(("fr_$fromUsername").hashCode(), notification)
        } catch (se: SecurityException) {
            Log.w("ReminderScheduler", "Friend notification post denied", se)
        }
    }
}
