package com.example.doingcheck;

import com.example.doingcheck.model.CheckinStatus;
import com.example.doingcheck.model.Habit;
import com.example.doingcheck.util.StreakCalculator;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public class StreakCalculatorTest {

    @Test
    public void testDailyStreakAcrossYearBoundary() {
        Habit habit = new Habit();
        habit.setSinceDate("2025-12-28");
        habit.setPeriodType(Habit.PERIOD_DAILY);

        Map<String, CheckinStatus> records = new HashMap<>();
        records.put("2025-12-30", CheckinStatus.DONE);
        records.put("2025-12-31", CheckinStatus.DONE);
        records.put("2026-01-01", CheckinStatus.DONE);
        records.put("2026-01-02", CheckinStatus.DONE);

        assertEquals(4, StreakCalculator.calculateStreak(habit, records, "2026-01-02"));

        // Unchecking 2026-01-01 breaks streak back to 1 (only 01-02 counts)
        records.remove("2026-01-01");
        assertEquals(1, StreakCalculator.calculateStreak(habit, records, "2026-01-02"));
    }

    @Test
    public void testDailyStreakWithLeaveDoesNotBreak() {
        Habit habit = new Habit();
        habit.setSinceDate("2026-11-01");
        habit.setPeriodType(Habit.PERIOD_DAILY);

        Map<String, CheckinStatus> records = new HashMap<>();
        records.put("2026-11-27", CheckinStatus.DONE);
        records.put("2026-11-28", CheckinStatus.LEAVE); // Leave preserves streak
        records.put("2026-11-29", CheckinStatus.DONE);
        records.put("2026-11-30", CheckinStatus.DONE);

        // 3 DONE days connected across 1 LEAVE day
        assertEquals(3, StreakCalculator.calculateStreak(habit, records, "2026-11-30"));
    }

    @Test
    public void testWeeklyScheduleSkipsNonScheduledDays() {
        Habit habit = new Habit();
        habit.setSinceDate("2026-11-20");
        habit.setPeriodType(Habit.PERIOD_WEEKLY);
        habit.setPeriodDays("1,3,5"); // Mon, Wed, Fri

        // 2026-11-25 (Wed), 2026-11-27 (Fri), 2026-11-30 (Mon)
        Map<String, CheckinStatus> records = new HashMap<>();
        records.put("2026-11-25", CheckinStatus.DONE);
        records.put("2026-11-27", CheckinStatus.DONE);
        records.put("2026-11-30", CheckinStatus.DONE);

        assertEquals(3, StreakCalculator.calculateStreak(habit, records, "2026-11-30"));

        // If Fri is LEAVE, streak is still 2 (Wed + Mon)
        records.put("2026-11-27", CheckinStatus.LEAVE);
        assertEquals(2, StreakCalculator.calculateStreak(habit, records, "2026-11-30"));
    }

    @Test
    public void testTodayPendingStillShowsActiveStreak() {
        Habit habit = new Habit();
        habit.setSinceDate("2026-11-01");
        habit.setPeriodType(Habit.PERIOD_DAILY);

        Map<String, CheckinStatus> records = new HashMap<>();
        records.put("2026-11-28", CheckinStatus.DONE);
        records.put("2026-11-29", CheckinStatus.DONE);
        // 2026-11-30 not yet checked in

        assertEquals(2, StreakCalculator.calculateStreak(habit, records, "2026-11-30"));
    }

    @Test
    public void testMonthlyCompletionRateExcludesLeave() {
        Habit habit = new Habit();
        habit.setSinceDate("2026-11-01");
        habit.setPeriodType(Habit.PERIOD_DAILY);

        // 4 days: 11-01 DONE, 11-02 LEAVE, 11-03 DONE, 11-04 UNCHECKED -> 2 / (4 - 1) = 67%
        Map<String, CheckinStatus> records = new HashMap<>();
        records.put("2026-11-01", CheckinStatus.DONE);
        records.put("2026-11-02", CheckinStatus.LEAVE);
        records.put("2026-11-03", CheckinStatus.DONE);

        int rate = StreakCalculator.calculateMonthlyCompletionRate(habit, records, 2026, 11, "2026-11-04");
        assertEquals(67, rate);
    }

    @Test
    public void testFutureCheckinsIgnoredInProductionMode() {
        Habit habit = new Habit();
        habit.setSinceDate("2026-11-30");
        habit.setPeriodType(Habit.PERIOD_DAILY);

        Map<String, CheckinStatus> records = new HashMap<>();
        records.put("2026-11-30", CheckinStatus.DONE);
        records.put("2026-12-01", CheckinStatus.DONE);
        records.put("2026-12-02", CheckinStatus.DONE);

        // Reference date is 2026-11-30 -> future records are ignored, streak is 1
        assertEquals(1, StreakCalculator.calculateStreak(habit, records, "2026-11-30"));
        assertEquals(0, StreakCalculator.calculateMonthlyCompletionRate(habit, records, 2026, 12, "2026-11-30"));
    }
}
