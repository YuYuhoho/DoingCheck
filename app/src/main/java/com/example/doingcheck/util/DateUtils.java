package com.example.doingcheck.util;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Pure Java Calendar-based date utilities compatible with API 24+.
 * All date strings use strict ISO format: YYYY-MM-DD.
 */
public final class DateUtils {

    private DateUtils() {}

    public static String today() {
        Calendar cal = Calendar.getInstance();
        return format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
    }

    public static int currentHour() {
        return Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
    }

    public static int currentMinute() {
        return Calendar.getInstance().get(Calendar.MINUTE);
    }

    public static String format(int year, int month1Based, int dayOfMonth) {
        return String.format(Locale.US, "%04d-%02d-%02d", year, month1Based, dayOfMonth);
    }

    public static int[] parse(String dateStr) {
        String[] parts = dateStr.split("-");
        return new int[] {
            Integer.parseInt(parts[0]),
            Integer.parseInt(parts[1]),
            Integer.parseInt(parts[2])
        };
    }

    public static Calendar toCalendar(String dateStr) {
        int[] ymd = parse(dateStr);
        Calendar cal = Calendar.getInstance();
        cal.clear();
        cal.set(ymd[0], ymd[1] - 1, ymd[2], 12, 0, 0);
        return cal;
    }

    public static String addDays(String dateStr, int deltaDays) {
        Calendar cal = toCalendar(dateStr);
        cal.add(Calendar.DAY_OF_MONTH, deltaDays);
        return format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
    }

    /**
     * Returns ISO day of week: 1 = Monday, ..., 7 = Sunday.
     */
    public static int getDayOfWeekIso(String dateStr) {
        Calendar cal = toCalendar(dateStr);
        int dow = cal.get(Calendar.DAY_OF_WEEK); // Sun=1, Mon=2, ..., Sat=7
        return dow == Calendar.SUNDAY ? 7 : (dow - 1);
    }

    public static int compare(String dateA, String dateB) {
        return dateA.compareTo(dateB);
    }

    /**
     * Returns 7 dates (Mon .. Sun) of the week containing anchorDate.
     */
    public static List<String> getWeekDates(String anchorDate) {
        int isoDow = getDayOfWeekIso(anchorDate);
        String monday = addDays(anchorDate, -(isoDow - 1));
        List<String> list = new ArrayList<>(7);
        for (int i = 0; i < 7; i++) {
            list.add(addDays(monday, i));
        }
        return list;
    }

    public static int getDaysInMonth(int year, int month1Based) {
        Calendar cal = Calendar.getInstance();
        cal.clear();
        cal.set(year, month1Based - 1, 1, 12, 0, 0);
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH);
    }

    /**
     * Returns day-of-month (1..31) for the nth occurrence of isoDow (1=Mon..7=Sun) in year/month.
     * Supports nth in 1..4, or nth = -1 for the last occurrence of isoDow in that month.
     */
    public static int getNthWeekdayOfMonth(int year, int month1Based, int nth, int isoDow) {
        if (isoDow < 1 || isoDow > 7) return -1;
        int daysInMonth = getDaysInMonth(year, month1Based);
        if (nth == -1) {
            int lastDayIso = getDayOfWeekIso(format(year, month1Based, daysInMonth));
            int diff = (lastDayIso - isoDow + 7) % 7;
            return daysInMonth - diff;
        }
        if (nth >= 1 && nth <= 4) {
            int firstDayIso = getDayOfWeekIso(format(year, month1Based, 1));
            int offset = (isoDow - firstDayIso + 7) % 7;
            int day = 1 + offset + (nth - 1) * 7;
            return day <= daysInMonth ? day : -1;
        }
        return -1;
    }

    /**
     * Returns 0-based Monday offset for the 1st of the month (0=Mon .. 6=Sun).
     */
    public static int getFirstDayOffsetMonBased(int year, int month1Based) {
        String first = format(year, month1Based, 1);
        return getDayOfWeekIso(first) - 1;
    }

    public static String formatMonthTitle(int year, int month1Based) {
        return String.format(Locale.TRADITIONAL_CHINESE, "%d 年 %d 月", year, month1Based);
    }

    public static String getDayOfMonthString(String dateStr) {
        return String.valueOf(parse(dateStr)[2]);
    }

    public static String getWeekdayLabelZh(String dateStr) {
        String[] labels = {"", "一", "二", "三", "四", "五", "六", "日"};
        return labels[getDayOfWeekIso(dateStr)];
    }
}
