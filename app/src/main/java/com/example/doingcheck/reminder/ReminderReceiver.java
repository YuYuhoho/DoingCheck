package com.example.doingcheck.reminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.example.doingcheck.data.HabitRepository;
import com.example.doingcheck.model.CheckinStatus;
import com.example.doingcheck.model.Habit;
import com.example.doingcheck.model.HabitReminder;
import com.example.doingcheck.util.DateUtils;
import com.example.doingcheck.util.PrefsManager;
import com.example.doingcheck.util.StreakCalculator;

/**
 * BroadcastReceiver triggered by AlarmManager for a specific HabitReminder slot.
 * Skips notifications if paused, not scheduled today, or already DONE / DONE_LATE / LEAVE.
 */
public class ReminderReceiver extends BroadcastReceiver {
    private static final String TAG = "ReminderReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        long habitId = intent.getLongExtra(ReminderScheduler.EXTRA_HABIT_ID, -1L);
        long reminderId = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, -1L);
        if (habitId <= 0 || reminderId <= 0) return;

        PrefsManager prefs = new PrefsManager(context);
        if (!prefs.isGlobalReminderEnabled()) {
            Log.d(TAG, "Global reminder disabled; ignoring alarm.");
            return;
        }

        HabitRepository repo = new HabitRepository(context);
        String today = DateUtils.today();
        Habit habit = repo.getHabitById(habitId, today);
        HabitReminder reminder = repo.getReminderById(reminderId);
        if (habit == null || reminder == null || habit.isPaused()
                || !habit.isReminderEnabled() || !reminder.isEnabled()) {
            return;
        }

        if (StreakCalculator.isScheduledOn(habit, today)) {
            CheckinStatus status = repo.getStatusOnDate(habitId, today);
            if (status == CheckinStatus.UNCHECKED) {
                new NotificationHelper(context).showHabitReminder(habit.getId(), habit.getName());
            } else {
                Log.d(TAG, "Habit already " + status + " today; skipping notification.");
            }
        }

        // Schedule next day's alarm for this slot
        ReminderScheduler.scheduleSingleReminder(context, habitId, reminder);
    }
}
