package com.example.doingcheck.util;

import com.example.doingcheck.model.CheckinStatus;
import com.example.doingcheck.model.Habit;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Core habit streak & completion-rate engine (T08 C3 & B2).
 * Rules:
 * - Only scheduled days (DAILY or matching WEEKLY days, >= sinceDate) count.
 * - Non-scheduled days do not break or increment streak.
 * - LEAVE (請假) on a scheduled day does NOT break streak (nor increment completed count).
 * - If today is scheduled and UNCHECKED, streak is evaluated starting from yesterday so
 *   today's pending check-in does not prematurely wipe the streak.
 * - Cross-month and cross-year boundaries are handled via DateUtils.
 */
public final class StreakCalculator {

    private StreakCalculator() {}

    public static Set<Integer> parseWeeklyDays(String periodDays) {
        Set<Integer> set = new HashSet<>();
        if (periodDays == null || periodDays.trim().isEmpty()) {
            return set;
        }
        String[] parts = periodDays.split(",");
        for (String p : parts) {
            try {
                int day = Integer.parseInt(p.trim());
                if (day >= 1 && day <= 7) {
                    set.add(day);
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return set;
    }

    public static boolean isScheduledOn(Habit habit, String dateStr) {
        if (habit.getSinceDate() != null && !habit.getSinceDate().isEmpty()) {
            if (DateUtils.compare(dateStr, habit.getSinceDate()) < 0) {
                return false;
            }
        }
        if (Habit.PERIOD_DAILY.equals(habit.getPeriodType())) {
            return true;
        }
        Set<Integer> weeklyDays = parseWeeklyDays(habit.getPeriodDays());
        if (weeklyDays.isEmpty()) {
            return true;
        }
        int isoDow = DateUtils.getDayOfWeekIso(dateStr);
        return weeklyDays.contains(isoDow);
    }

    /**
     * Calculates current consecutive completed days up to referenceDate (typically today).
     * Any records after referenceDate are ignored in production mode.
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

        // Guard upper bound (e.g., 3650 days = 10 years) to prevent any infinite loop
        int guard = 0;
        while (DateUtils.compare(cursor, since) >= 0 && guard < 3650) {
            guard++;
            if (!isScheduledOn(habit, cursor)) {
                cursor = DateUtils.addDays(cursor, -1);
                continue;
            }
            CheckinStatus status = recordsByDate.getOrDefault(cursor, CheckinStatus.UNCHECKED);
            if (status == CheckinStatus.DONE) {
                streak++;
            } else if (status == CheckinStatus.LEAVE) {
                // Leave preserves streak without incrementing
            } else {
                // Missed a scheduled day -> streak ends
                break;
            }
            cursor = DateUtils.addDays(cursor, -1);
        }

        return streak;
    }

    /**
     * Calculates completion rate percentage (0..100) for a given year/month up to upperBoundDate (e.g. today).
     * Scheduled days marked LEAVE are excluded from the denominator.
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
            if (status == CheckinStatus.DONE) {
                doneCount++;
            }
        }

        if (denominator == 0) {
            return 0;
        }
        return Math.round((doneCount * 100f) / denominator);
    }
}
