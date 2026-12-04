package com.example.doingcheck.util;

import com.example.doingcheck.model.CheckinStatus;
import com.example.doingcheck.model.Habit;
import com.example.doingcheck.model.HabitScheduleRule;

import java.util.List;
import java.util.Map;

/**
 * Core habit streak, completion-rate, and on-time/late evaluation engine (T08 C3 & B2).
 * Rules:
 * - Strictly 1 check-in per habit per day (UNIQUE(habit_id, record_date)).
 * - Supports DAILY (default), WEEKLY (specific weekdays), MONTHLY (day-of-month or nth-weekday).
 * - Target time: NULL = 不定時 (always DONE); explicit time uses deadline + 30-min grace -> DONE or DONE_LATE.
 * - Both DONE and DONE_LATE count toward streak and completion rate.
 * - LEAVE preserves streak without incrementing and is excluded from completion-rate denominator.
 */
public final class StreakCalculator {

    public static final int GRACE_MINUTES = 30;

    private StreakCalculator() {}

    /**
     * Resolves whether checking in on recordDate at (nowDate, nowHour, nowMinute)
     * is DONE (on-time) or DONE_LATE (late or retroactive past-day check-in).
     */
    public static CheckinStatus resolveCompletionStatus(
            Habit habit,
            String recordDate,
            String nowDate,
            int nowHour,
            int nowMinute
    ) {
        if (habit == null || !habit.hasTargetTime()) {
            return CheckinStatus.DONE;
        }
        if (DateUtils.compare(recordDate, nowDate) < 0) {
            return CheckinStatus.DONE_LATE;
        }
        int targetMinutes = habit.getTargetHour() * 60 + habit.getTargetMinute();
        int deadlineMinutes = targetMinutes + GRACE_MINUTES;
        int currentMinutes = nowHour * 60 + nowMinute;
        return currentMinutes <= deadlineMinutes ? CheckinStatus.DONE : CheckinStatus.DONE_LATE;
    }

    public static boolean isScheduledOn(Habit habit, String dateStr) {
        if (habit == null || dateStr == null) return false;
        if (habit.getSinceDate() != null && !habit.getSinceDate().isEmpty()) {
            if (DateUtils.compare(dateStr, habit.getSinceDate()) < 0) {
                return false;
            }
        }
        if (Habit.PERIOD_DAILY.equals(habit.getPeriodType())) {
            return true;
        }
        List<HabitScheduleRule> rules = habit.getScheduleRules();
        if (rules == null || rules.isEmpty()) {
            return Habit.PERIOD_WEEKLY.equals(habit.getPeriodType());
        }
        if (Habit.PERIOD_WEEKLY.equals(habit.getPeriodType())) {
            int isoDow = DateUtils.getDayOfWeekIso(dateStr);
            for (HabitScheduleRule r : rules) {
                if (r.getDayValue() == isoDow) {
                    return true;
                }
            }
            return false;
        }
        if (Habit.PERIOD_MONTHLY.equals(habit.getPeriodType())) {
            int[] ymd = DateUtils.parse(dateStr);
            int year = ymd[0];
            int month = ymd[1];
            int day = ymd[2];
            if (Habit.MODE_NTH_WEEKDAY.equals(habit.getScheduleMode())) {
                for (HabitScheduleRule r : rules) {
                    int matchedDay = DateUtils.getNthWeekdayOfMonth(year, month, r.getWeekOrdinal(), r.getDayValue());
                    if (matchedDay == day) {
                        return true;
                    }
                }
                return false;
            } else {
                int daysInMonth = DateUtils.getDaysInMonth(year, month);
                for (HabitScheduleRule r : rules) {
                    int effectiveDay = Math.min(r.getDayValue(), daysInMonth);
                    if (day == effectiveDay) {
                        return true;
                    }
                }
                return false;
            }
        }
        return false;
    }

    /**
     * Calculates current consecutive completed scheduled days up to referenceDate (typically today).
     * Both DONE and DONE_LATE increment streak; LEAVE preserves streak; unchecking recalculates immediately.
     */
    public static int calculateStreak(Habit habit, Map<String, CheckinStatus> recordsByDate, String referenceDate) {
        if (habit == null || referenceDate == null) {
            return 0;
        }
        String since = (habit.getSinceDate() == null || habit.getSinceDate().isEmpty())
                ? "1970-01-01"
                : habit.getSinceDate();
        if (DateUtils.compare(referenceDate, since) < 0) {
            return 0;
        }

        int streak = 0;
        String cursor = referenceDate;

        // If referenceDate is scheduled and still UNCHECKED, start checking from yesterday
        // so users still see their active streak before completing today's check-in.
        if (isScheduledOn(habit, cursor)) {
            CheckinStatus refStatus = recordsByDate.getOrDefault(cursor, CheckinStatus.UNCHECKED);
            if (refStatus == CheckinStatus.UNCHECKED) {
                cursor = DateUtils.addDays(cursor, -1);
            }
        }

        int guard = 0;
        while (DateUtils.compare(cursor, since) >= 0 && guard < 3650) {
            guard++;
            if (!isScheduledOn(habit, cursor)) {
                cursor = DateUtils.addDays(cursor, -1);
                continue;
            }
            CheckinStatus status = recordsByDate.getOrDefault(cursor, CheckinStatus.UNCHECKED);
            if (status.isCompleted()) {
                streak++;
            } else if (status == CheckinStatus.LEAVE) {
                // Leave preserves streak without incrementing
            } else {
                break;
            }
            cursor = DateUtils.addDays(cursor, -1);
        }
        return streak;
    }

    /**
     * Calculates completion rate percentage (0..100) for a given year/month up to upperBoundDate.
     * Both DONE and DONE_LATE count as completed; LEAVE is excluded from the denominator.
     */
    public static int calculateMonthlyCompletionRate(
            Habit habit,
            Map<String, CheckinStatus> recordsByDate,
            int year,
            int month1Based,
            String upperBoundDate
    ) {
        int daysInMonth = DateUtils.getDaysInMonth(year, month1Based);
        int denominator = 0;
        int doneCount = 0;

        for (int day = 1; day <= daysInMonth; day++) {
            String dateStr = DateUtils.format(year, month1Based, day);
            if (DateUtils.compare(dateStr, upperBoundDate) > 0) {
                break;
            }
            if (!isScheduledOn(habit, dateStr)) {
                continue;
            }
            CheckinStatus status = recordsByDate.getOrDefault(dateStr, CheckinStatus.UNCHECKED);
            if (status == CheckinStatus.LEAVE) {
                continue;
            }
            denominator++;
            if (status.isCompleted()) {
                doneCount++;
            }
        }

        if (denominator == 0) {
            return 0;
        }
        return Math.round((doneCount * 100f) / denominator);
    }
}
