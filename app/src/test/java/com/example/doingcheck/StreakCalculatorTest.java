package com.example.doingcheck;

import com.example.doingcheck.model.CheckinStatus;
import com.example.doingcheck.model.Habit;
import com.example.doingcheck.model.HabitScheduleRule;
import com.example.doingcheck.util.StreakCalculator;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class StreakCalculatorTest {

    @Test
    public void testDailyStreakAcrossYearBoundaryAndUncheck() {
        Habit habit = new Habit();
        habit.setSinceDate("2025-12-28");
        habit.setPeriodType(Habit.PERIOD_DAILY);

        Map<String, CheckinStatus> records = new HashMap<>();
        records.put("2025-12-30", CheckinStatus.DONE);
        records.put("2025-12-31", CheckinStatus.DONE_LATE); // Late still counts toward streak!
        records.put("2026-01-01", CheckinStatus.DONE);
        records.put("2026-01-02", CheckinStatus.DONE);

        assertEquals(4, StreakCalculator.calculateStreak(habit, records, "2026-01-02"));

        // Unchecking 2026-01-01 breaks streak back to 1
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
        records.put("2026-11-28", CheckinStatus.LEAVE);
        records.put("2026-11-29", CheckinStatus.DONE_LATE);
        records.put("2026-11-30", CheckinStatus.DONE);

        assertEquals(3, StreakCalculator.calculateStreak(habit, records, "2026-11-30"));
    }

    @Test
    public void testResolveCompletionStatusAnytimeVsGracePeriod() {
        // Default: anytime (NULL target time) -> always DONE
        Habit anytime = new Habit();
        anytime.setPeriodType(Habit.PERIOD_DAILY);
        assertEquals(CheckinStatus.DONE,
                StreakCalculator.resolveCompletionStatus(anytime, "2026-12-01", "2026-12-04", 23, 50));

        // Explicit target time: 08:00 (+30 min grace => <= 08:30 is DONE, >= 08:31 is DONE_LATE)
        Habit timed = new Habit();
        timed.setPeriodType(Habit.PERIOD_DAILY);
        timed.setTargetTime(8, 0);

        assertEquals(CheckinStatus.DONE,
                StreakCalculator.resolveCompletionStatus(timed, "2026-12-04", "2026-12-04", 7, 55));
        assertEquals(CheckinStatus.DONE,
                StreakCalculator.resolveCompletionStatus(timed, "2026-12-04", "2026-12-04", 8, 30));
        assertEquals(CheckinStatus.DONE_LATE,
                StreakCalculator.resolveCompletionStatus(timed, "2026-12-04", "2026-12-04", 8, 31));
        // Retroactive check-in for a past date -> DONE_LATE
        assertEquals(CheckinStatus.DONE_LATE,
                StreakCalculator.resolveCompletionStatus(timed, "2026-12-03", "2026-12-04", 7, 0));
    }

    @Test
    public void testWeeklyScheduleRulesSkipNonScheduledDays() {
        Habit habit = new Habit();
        habit.setSinceDate("2026-11-20");
        habit.setPeriodType(Habit.PERIOD_WEEKLY);
        habit.setScheduleMode(Habit.MODE_FIXED);
        habit.setScheduleRules(Arrays.asList(
                new HabitScheduleRule(1, 0), // Mon
                new HabitScheduleRule(3, 0), // Wed
                new HabitScheduleRule(5, 0)  // Fri
        ));

        Map<String, CheckinStatus> records = new HashMap<>();
        records.put("2026-11-25", CheckinStatus.DONE);      // Wed
        records.put("2026-11-27", CheckinStatus.DONE_LATE); // Fri
        records.put("2026-11-30", CheckinStatus.DONE);      // Mon

        assertEquals(3, StreakCalculator.calculateStreak(habit, records, "2026-11-30"));

        records.put("2026-11-27", CheckinStatus.LEAVE);
        assertEquals(2, StreakCalculator.calculateStreak(habit, records, "2026-11-30"));
    }

    @Test
    public void testMonthlyFixedDay31ClampsToShortMonths() {
        Habit habit = new Habit();
        habit.setSinceDate("2024-01-01");
        habit.setPeriodType(Habit.PERIOD_MONTHLY);
        habit.setScheduleMode(Habit.MODE_FIXED);
        habit.setScheduleRules(Collections.singletonList(new HabitScheduleRule(31, 0)));

        assertTrue(StreakCalculator.isScheduledOn(habit, "2024-01-31"));
        assertTrue(StreakCalculator.isScheduledOn(habit, "2024-02-29")); // leap year
        assertFalse(StreakCalculator.isScheduledOn(habit, "2024-02-28"));
        assertTrue(StreakCalculator.isScheduledOn(habit, "2025-02-28")); // non-leap year
        assertTrue(StreakCalculator.isScheduledOn(habit, "2025-04-30")); // 30-day month

        Map<String, CheckinStatus> records = new HashMap<>();
        records.put("2024-01-31", CheckinStatus.DONE);
        records.put("2024-02-29", CheckinStatus.DONE_LATE);
        records.put("2024-03-31", CheckinStatus.DONE);
        assertEquals(3, StreakCalculator.calculateStreak(habit, records, "2024-03-31"));
    }

    @Test
    public void testMonthlyNthWeekdaySchedule() {
        Habit habit = new Habit();
        habit.setSinceDate("2026-10-01");
        habit.setPeriodType(Habit.PERIOD_MONTHLY);
        habit.setScheduleMode(Habit.MODE_NTH_WEEKDAY);
        habit.setScheduleRules(Collections.singletonList(new HabitScheduleRule(6, 1))); // 1st Saturday

        assertTrue(StreakCalculator.isScheduledOn(habit, "2026-10-03"));
        assertTrue(StreakCalculator.isScheduledOn(habit, "2026-11-07"));
        assertTrue(StreakCalculator.isScheduledOn(habit, "2026-12-05"));
        assertFalse(StreakCalculator.isScheduledOn(habit, "2026-12-12"));

        Map<String, CheckinStatus> records = new HashMap<>();
        records.put("2026-10-03", CheckinStatus.DONE);
        records.put("2026-11-07", CheckinStatus.DONE);
        records.put("2026-12-05", CheckinStatus.DONE_LATE);
        assertEquals(3, StreakCalculator.calculateStreak(habit, records, "2026-12-05"));
    }

    @Test
    public void testTodayPendingStillShowsActiveStreak() {
        Habit habit = new Habit();
        habit.setSinceDate("2026-11-01");
        habit.setPeriodType(Habit.PERIOD_DAILY);

        Map<String, CheckinStatus> records = new HashMap<>();
        records.put("2026-11-28", CheckinStatus.DONE);
        records.put("2026-11-29", CheckinStatus.DONE_LATE);

        assertEquals(2, StreakCalculator.calculateStreak(habit, records, "2026-11-30"));
    }

    @Test
    public void testMonthlyCompletionRateIncludesLateAndExcludesLeave() {
        Habit habit = new Habit();
        habit.setSinceDate("2026-11-01");
        habit.setPeriodType(Habit.PERIOD_DAILY);

        // 4 days: 11-01 DONE, 11-02 LEAVE, 11-03 DONE_LATE, 11-04 UNCHECKED -> 2 / 3 = 67%
        Map<String, CheckinStatus> records = new HashMap<>();
        records.put("2026-11-01", CheckinStatus.DONE);
        records.put("2026-11-02", CheckinStatus.LEAVE);
        records.put("2026-11-03", CheckinStatus.DONE_LATE);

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

        assertEquals(1, StreakCalculator.calculateStreak(habit, records, "2026-11-30"));
        assertEquals(0, StreakCalculator.calculateMonthlyCompletionRate(habit, records, 2026, 12, "2026-11-30"));
    }
}
