package com.example.doingcheck.reminder;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import com.example.doingcheck.data.HabitRepository;
import com.example.doingcheck.model.Habit;
import com.example.doingcheck.util.DateUtils;
import com.example.doingcheck.util.PrefsManager;

import java.util.Calendar;
import java.util.List;

/**
 * Schedules/cancels per-habit daily alarms via AlarmManager.
 */
public final class ReminderScheduler {
    private static final String TAG = "ReminderScheduler";
    public static final String EXTRA_HABIT_ID = "reminder_habit_id";

    private ReminderScheduler() {}

    public static void scheduleHabitReminder(Context context, Habit habit) {
        if (habit == null) return;
        PrefsManager prefs = new PrefsManager(context);
        if (!prefs.isGlobalReminderEnabled() || !habit.isReminderEnabled() || habit.isPaused()) {
            cancelHabitReminder(context, habit.getId());
            return;
        }

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        PendingIntent pi = buildPendingIntent(context, habit.getId());

        Calendar trigger = Calendar.getInstance();
        trigger.set(Calendar.HOUR_OF_DAY, habit.getReminderHour());
        trigger.set(Calendar.MINUTE, habit.getReminderMinute());
        trigger.set(Calendar.SECOND, 0);
        trigger.set(Calendar.MILLISECOND, 0);

        if (trigger.getTimeInMillis() <= System.currentTimeMillis()) {
            trigger.add(Calendar.DAY_OF_MONTH, 1);
        }

        scheduleAlarmCompat(alarmManager, trigger.getTimeInMillis(), pi);
        Log.d(TAG, "Scheduled reminder for habitId=" + habit.getId()
                + " at " + habit.getReminderHour() + ":" + habit.getReminderMinute());
    }

    public static void cancelHabitReminder(Context context, long habitId) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;
        PendingIntent pi = buildPendingIntent(context, habitId);
        alarmManager.cancel(pi);
        Log.d(TAG, "Cancelled reminder for habitId=" + habitId);
    }

    public static void rescheduleAll(Context context) {
        HabitRepository repo = new HabitRepository(context);
        List<Habit> habits = repo.getAllHabits(DateUtils.today());
        PrefsManager prefs = new PrefsManager(context);
        boolean globalEnabled = prefs.isGlobalReminderEnabled();
        for (Habit h : habits) {
            if (globalEnabled && h.isReminderEnabled() && !h.isPaused()) {
                scheduleHabitReminder(context, h);
            } else {
                cancelHabitReminder(context, h.getId());
            }
        }
    }

    private static PendingIntent buildPendingIntent(Context context, long habitId) {
        Intent intent = new Intent(context.getApplicationContext(), ReminderReceiver.class);
        intent.putExtra(EXTRA_HABIT_ID, habitId);
        return PendingIntent.getBroadcast(
                context.getApplicationContext(),
                (int) habitId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    private static void scheduleAlarmCompat(AlarmManager alarmManager, long triggerAtMillis, PendingIntent pi) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
        }
    }
}
