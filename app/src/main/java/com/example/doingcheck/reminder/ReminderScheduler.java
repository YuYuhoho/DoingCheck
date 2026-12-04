package com.example.doingcheck.reminder;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import com.example.doingcheck.data.HabitRepository;
import com.example.doingcheck.model.Habit;
import com.example.doingcheck.model.HabitReminder;
import com.example.doingcheck.util.DateUtils;
import com.example.doingcheck.util.PrefsManager;

import java.util.Calendar;
import java.util.List;

/**
 * Schedules/cancels multiple daily alarms per habit via AlarmManager.
 * Each HabitReminder row uses its unique DB id as the PendingIntent requestCode.
 */
public final class ReminderScheduler {
    private static final String TAG = "ReminderScheduler";
    public static final String EXTRA_HABIT_ID = "reminder_habit_id";
    public static final String EXTRA_REMINDER_ID = "reminder_slot_id";

    private ReminderScheduler() {}

    public static void scheduleHabitReminders(Context context, Habit habit) {
        if (habit == null) return;
        List<HabitReminder> reminders = habit.getReminders();
        if (reminders == null || reminders.isEmpty()) return;

        PrefsManager prefs = new PrefsManager(context);
        boolean active = prefs.isGlobalReminderEnabled() && habit.isReminderEnabled() && !habit.isPaused();

        for (HabitReminder r : reminders) {
            if (active && r.isEnabled()) {
                scheduleSingleReminder(context, habit.getId(), r);
            } else {
                cancelSingleReminder(context, habit.getId(), r.getId());
            }
        }
    }

    public static void scheduleSingleReminder(Context context, long habitId, HabitReminder reminder) {
        if (reminder == null || reminder.getId() <= 0) return;
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        PendingIntent pi = buildPendingIntent(context, habitId, reminder.getId());

        Calendar trigger = Calendar.getInstance();
        trigger.set(Calendar.HOUR_OF_DAY, reminder.getHour());
        trigger.set(Calendar.MINUTE, reminder.getMinute());
        trigger.set(Calendar.SECOND, 0);
        trigger.set(Calendar.MILLISECOND, 0);

        if (trigger.getTimeInMillis() <= System.currentTimeMillis()) {
            trigger.add(Calendar.DAY_OF_MONTH, 1);
        }

        scheduleAlarmCompat(alarmManager, trigger.getTimeInMillis(), pi);
        Log.d(TAG, "Scheduled reminder id=" + reminder.getId() + " habitId=" + habitId
                + " at " + reminder.getFormattedTime());
    }

    public static void cancelHabitReminders(Context context, long habitId, List<HabitReminder> reminders) {
        if (reminders == null) return;
        for (HabitReminder r : reminders) {
            if (r != null && r.getId() > 0) {
                cancelSingleReminder(context, habitId, r.getId());
            }
        }
    }

    public static void cancelSingleReminder(Context context, long habitId, long reminderId) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;
        PendingIntent pi = buildPendingIntent(context, habitId, reminderId);
        alarmManager.cancel(pi);
        Log.d(TAG, "Cancelled reminder id=" + reminderId + " habitId=" + habitId);
    }

    public static void rescheduleAll(Context context) {
        HabitRepository repo = new HabitRepository(context);
        List<Habit> habits = repo.getAllHabits(DateUtils.today());
        for (Habit h : habits) {
            scheduleHabitReminders(context, h);
        }
    }

    private static PendingIntent buildPendingIntent(Context context, long habitId, long reminderId) {
        Intent intent = new Intent(context.getApplicationContext(), ReminderReceiver.class);
        intent.putExtra(EXTRA_HABIT_ID, habitId);
        intent.putExtra(EXTRA_REMINDER_ID, reminderId);
        return PendingIntent.getBroadcast(
                context.getApplicationContext(),
                (int) reminderId,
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
