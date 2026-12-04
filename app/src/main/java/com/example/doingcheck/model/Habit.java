package com.example.doingcheck.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class Habit {
    public static final String PERIOD_DAILY = "DAILY";
    public static final String PERIOD_WEEKLY = "WEEKLY";
    public static final String PERIOD_MONTHLY = "MONTHLY";

    public static final String MODE_FIXED = "FIXED";
    public static final String MODE_NTH_WEEKDAY = "NTH_WEEKDAY";

    private long id;
    private String name;
    private String sinceDate;       // YYYY-MM-DD
    private String periodType;      // DAILY (default), WEEKLY, MONTHLY
    private String scheduleMode;    // FIXED (default), NTH_WEEKDAY (for MONTHLY)
    private Integer targetHour;     // NULL = 不定時 (default); 0..23 = explicit target time
    private Integer targetMinute;   // NULL = 不定時 (default); 0..59 = explicit target time
    private String reason;
    private boolean paused;
    private int sortOrder;
    private boolean reminderEnabled;
    private long createdAt;
    private long updatedAt;

    // Normalized child relations & transient UI fields
    private List<HabitScheduleRule> scheduleRules = new ArrayList<>();
    private List<HabitReminder> reminders = new ArrayList<>();
    private List<Category> categories = new ArrayList<>();
    private int currentStreak;
    private CheckinStatus statusOnDate = CheckinStatus.UNCHECKED;

    public Habit() {
        this.periodType = PERIOD_DAILY;
        this.scheduleMode = MODE_FIXED;
        this.targetHour = null;
        this.targetMinute = null;
        this.reason = "";
    }

    public boolean hasTargetTime() {
        return targetHour != null && targetMinute != null;
    }

    public void clearTargetTime() {
        this.targetHour = null;
        this.targetMinute = null;
    }

    public void setTargetTime(int hour, int minute) {
        this.targetHour = hour;
        this.targetMinute = minute;
    }

    public String getTargetTimeFormatted() {
        if (!hasTargetTime()) return "不定時";
        return String.format(Locale.US, "%02d:%02d", targetHour, targetMinute);
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSinceDate() {
        return sinceDate;
    }

    public void setSinceDate(String sinceDate) {
        this.sinceDate = sinceDate;
    }

    public String getPeriodType() {
        return periodType;
    }

    public void setPeriodType(String periodType) {
        this.periodType = periodType == null ? PERIOD_DAILY : periodType;
    }

    public String getScheduleMode() {
        return scheduleMode;
    }

    public void setScheduleMode(String scheduleMode) {
        this.scheduleMode = scheduleMode == null ? MODE_FIXED : scheduleMode;
    }

    public Integer getTargetHour() {
        return targetHour;
    }

    public void setTargetHour(Integer targetHour) {
        this.targetHour = targetHour;
    }

    public Integer getTargetMinute() {
        return targetMinute;
    }

    public void setTargetMinute(Integer targetMinute) {
        this.targetMinute = targetMinute;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason == null ? "" : reason;
    }

    public boolean isPaused() {
        return paused;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    public boolean isReminderEnabled() {
        return reminderEnabled;
    }

    public void setReminderEnabled(boolean reminderEnabled) {
        this.reminderEnabled = reminderEnabled;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<HabitScheduleRule> getScheduleRules() {
        return scheduleRules;
    }

    public void setScheduleRules(List<HabitScheduleRule> scheduleRules) {
        this.scheduleRules = scheduleRules == null ? new ArrayList<>() : scheduleRules;
    }

    public List<HabitReminder> getReminders() {
        return reminders;
    }

    public void setReminders(List<HabitReminder> reminders) {
        this.reminders = reminders == null ? new ArrayList<>() : reminders;
    }

    public List<Category> getCategories() {
        return categories;
    }

    public void setCategories(List<Category> categories) {
        this.categories = categories == null ? new ArrayList<>() : categories;
    }

    public int getCurrentStreak() {
        return currentStreak;
    }

    public void setCurrentStreak(int currentStreak) {
        this.currentStreak = currentStreak;
    }

    public CheckinStatus getStatusOnDate() {
        return statusOnDate;
    }

    public void setStatusOnDate(CheckinStatus statusOnDate) {
        this.statusOnDate = statusOnDate == null ? CheckinStatus.UNCHECKED : statusOnDate;
    }

    public String getPeriodSummary() {
        String timeSuffix = hasTargetTime() ? (" " + getTargetTimeFormatted()) : "（不定時）";
        if (PERIOD_DAILY.equals(periodType)) {
            return "每日" + timeSuffix;
        }
        if (PERIOD_WEEKLY.equals(periodType)) {
            if (scheduleRules == null || scheduleRules.isEmpty()) {
                return "每週" + timeSuffix;
            }
            String[] labels = {"", "一", "二", "三", "四", "五", "六", "日"};
            List<HabitScheduleRule> sorted = new ArrayList<>(scheduleRules);
            Collections.sort(sorted, Comparator.comparingInt(HabitScheduleRule::getDayValue));
            StringBuilder sb = new StringBuilder("每週 ");
            boolean first = true;
            for (HabitScheduleRule r : sorted) {
                int day = r.getDayValue();
                if (day >= 1 && day <= 7) {
                    if (!first) sb.append("、");
                    sb.append(labels[day]);
                    first = false;
                }
            }
            return sb.append(timeSuffix).toString();
        }
        if (PERIOD_MONTHLY.equals(periodType)) {
            if (scheduleRules == null || scheduleRules.isEmpty()) {
                return "每月" + timeSuffix;
            }
            if (MODE_NTH_WEEKDAY.equals(scheduleMode)) {
                String[] labels = {"", "一", "二", "三", "四", "五", "六", "日"};
                StringBuilder sb = new StringBuilder("每月 ");
                boolean first = true;
                for (HabitScheduleRule r : scheduleRules) {
                    int nth = r.getWeekOrdinal();
                    int dow = r.getDayValue();
                    if (dow < 1 || dow > 7) continue;
                    if (!first) sb.append("、");
                    if (nth == -1) {
                        sb.append("最後一個週").append(labels[dow]);
                    } else if (nth >= 1 && nth <= 4) {
                        sb.append("第").append(nth).append("個週").append(labels[dow]);
                    }
                    first = false;
                }
                return sb.append(timeSuffix).toString();
            } else {
                List<HabitScheduleRule> sorted = new ArrayList<>(scheduleRules);
                Collections.sort(sorted, Comparator.comparingInt(HabitScheduleRule::getDayValue));
                StringBuilder sb = new StringBuilder("每月 ");
                boolean first = true;
                for (HabitScheduleRule r : sorted) {
                    int day = r.getDayValue();
                    if (day >= 1 && day <= 31) {
                        if (!first) sb.append("、");
                        sb.append(day);
                        first = false;
                    }
                }
                return sb.append(" 號").append(timeSuffix).toString();
            }
        }
        return "每日" + timeSuffix;
    }
}
