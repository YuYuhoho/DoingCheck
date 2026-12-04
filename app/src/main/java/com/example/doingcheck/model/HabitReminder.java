package com.example.doingcheck.model;

import java.util.Locale;

/**
 * Atomic daily reminder slot for 3NF normalization (habit_reminders, 1:N with habits).
 */
public class HabitReminder {
    private long id;
    private long habitId;
    private int hour;
    private int minute;
    private boolean enabled;

    public HabitReminder() {
        this.hour = 9;
        this.minute = 0;
        this.enabled = true;
    }

    public HabitReminder(int hour, int minute) {
        this(0L, 0L, hour, minute, true);
    }

    public HabitReminder(long id, long habitId, int hour, int minute, boolean enabled) {
        this.id = id;
        this.habitId = habitId;
        this.hour = hour;
        this.minute = minute;
        this.enabled = enabled;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getHabitId() {
        return habitId;
    }

    public void setHabitId(long habitId) {
        this.habitId = habitId;
    }

    public int getHour() {
        return hour;
    }

    public void setHour(int hour) {
        this.hour = hour;
    }

    public int getMinute() {
        return minute;
    }

    public void setMinute(int minute) {
        this.minute = minute;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getFormattedTime() {
        return String.format(Locale.US, "%02d:%02d", hour, minute);
    }
}
