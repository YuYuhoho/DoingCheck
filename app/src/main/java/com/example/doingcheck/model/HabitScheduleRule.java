package com.example.doingcheck.model;

/**
 * Atomic schedule rule row for 3NF normalization (habit_schedule_rules, 1:N with habits).
 * - WEEKLY (FIXED): weekOrdinal = 0, dayValue = 1..7 (1=Mon..7=Sun)
 * - MONTHLY (FIXED): weekOrdinal = 0, dayValue = 1..31
 * - MONTHLY (NTH_WEEKDAY): weekOrdinal = 1..4 or -1 (last), dayValue = 1..7
 */
public class HabitScheduleRule {
    private long id;
    private long habitId;
    private int dayValue;
    private int weekOrdinal;

    public HabitScheduleRule() {}

    public HabitScheduleRule(int dayValue, int weekOrdinal) {
        this(0L, 0L, dayValue, weekOrdinal);
    }

    public HabitScheduleRule(long id, long habitId, int dayValue, int weekOrdinal) {
        this.id = id;
        this.habitId = habitId;
        this.dayValue = dayValue;
        this.weekOrdinal = weekOrdinal;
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

    public int getDayValue() {
        return dayValue;
    }

    public void setDayValue(int dayValue) {
        this.dayValue = dayValue;
    }

    public int getWeekOrdinal() {
        return weekOrdinal;
    }

    public void setWeekOrdinal(int weekOrdinal) {
        this.weekOrdinal = weekOrdinal;
    }
}
