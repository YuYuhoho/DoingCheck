package com.example.doingcheck;

import com.example.doingcheck.util.DateUtils;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

public class DateUtilsTest {

    @Test
    public void testAddDaysAcrossMonthAndLeapYear() {
        assertEquals("2024-02-29", DateUtils.addDays("2024-02-28", 1));
        assertEquals("2024-03-01", DateUtils.addDays("2024-02-29", 1));
        assertEquals("2025-03-01", DateUtils.addDays("2025-02-28", 1));
        assertEquals("2026-01-01", DateUtils.addDays("2025-12-31", 1));
        assertEquals("2025-12-31", DateUtils.addDays("2026-01-01", -1));
    }

    @Test
    public void testGetDayOfWeekIso() {
        // 2026-11-30 is Monday (1)
        assertEquals(1, DateUtils.getDayOfWeekIso("2026-11-30"));
        assertEquals(7, DateUtils.getDayOfWeekIso("2026-12-06"));
    }

    @Test
    public void testGetWeekDates() {
        List<String> week = DateUtils.getWeekDates("2026-12-02"); // Wed
        assertEquals(7, week.size());
        assertEquals("2026-11-30", week.get(0));
        assertEquals("2026-12-06", week.get(6));
    }

    @Test
    public void testGetNthWeekdayOfMonth() {
        // Dec 2026: Dec 1 is Tue (2)
        assertEquals(5, DateUtils.getNthWeekdayOfMonth(2026, 12, 1, 6));   // 1st Saturday
        assertEquals(14, DateUtils.getNthWeekdayOfMonth(2026, 12, 2, 1));  // 2nd Monday
        assertEquals(28, DateUtils.getNthWeekdayOfMonth(2026, 12, -1, 1)); // Last Monday
        assertEquals(31, DateUtils.getNthWeekdayOfMonth(2026, 12, -1, 4)); // Last Thursday
    }
}
