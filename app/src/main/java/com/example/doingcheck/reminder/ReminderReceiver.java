package com.example.doingcheck.reminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.example.doingcheck.data.HabitRepository;
import com.example.doingcheck.model.CheckinStatus;
import com.example.doingcheck.model.Habit;
import com.example.doingcheck.util.DateUtils;
import com.example.doingcheck.util.PrefsManager;
import com.example.doingcheck.util.StreakCalculator;

/**
 * BroadcastReceiver triggered by AlarmManager for habit reminders.
 * Filters out paused habits, non-scheduled days, and already checked-in / leaved habits.
 */
public class ReminderReceiver extends BroadcastReceiver {
    private static final String TAG = "ReminderReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        long habitId = intent.getLongExtra(ReminderScheduler.EXTRA_HABIT_ID, -1L);
        if (habitId <= 0) return;

        PrefsManager prefs = new PrefsManager(context);
        if (!prefs.isGlobalReminderEnabled()) {
            Log.d(TAG, "Global reminder disabled; ignoring alarm.");
            return;
        }

        HabitRepository repo = new HabitRepository(context);
        String today = DateUtils.today();
        Habit habit = repo.getHabitById(habitId, today);
        if (habit == null || habit.isPaused() || !habit.isReminderEnabled()) {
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

        // Schedule next day's alarm
        ReminderScheduler.scheduleHabitReminder(context, habit);
    }
}
