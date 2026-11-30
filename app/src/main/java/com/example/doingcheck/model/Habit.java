package com.example.doingcheck.model;

import java.util.ArrayList;
import java.util.List;

public class Habit {
    public static final String PERIOD_DAILY = "DAILY";
    public static final String PERIOD_WEEKLY = "WEEKLY";

    private long id;
    private String name;
    private String sinceDate;       // YYYY-MM-DD
    private String periodType;      // DAILY or WEEKLY
    private String periodDays;      // e.g. "1,3,5" (1=Mon .. 7=Sun)
    private String reason;
    private boolean paused;
    private int sortOrder;
    private boolean reminderEnabled;
    private int reminderHour;
    private int reminderMinute;
    private long createdAt;
    private long updatedAt;

    // Transient UI fields
    private List<Category> categories = new ArrayList<>();
    private int currentStreak;
    private CheckinStatus statusOnDate = CheckinStatus.UNCHECKED;

    public Habit() {
        this.periodType = PERIOD_DAILY;
        this.periodDays = "";
        this.reason = "";
        this.reminderHour = 9;
        this.reminderMinute = 0;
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
        this.periodType = periodType;
    }

    public String getPeriodDays() {
        return periodDays;
    }

    public void setPeriodDays(String periodDays) {
        this.periodDays = periodDays == null ? "" : periodDays;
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

    public int getReminderHour() {
        return reminderHour;
    }

    public void setReminderHour(int reminderHour) {
        this.reminderHour = reminderHour;
    }

    public int getReminderMinute() {
        return reminderMinute;
    }

    public void setReminderMinute(int reminderMinute) {
        this.reminderMinute = reminderMinute;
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
        if (PERIOD_DAILY.equals(periodType)) {
            return "每天";
        }
        if (periodDays == null || periodDays.trim().isEmpty()) {
            return "每週";
        }
        String[] labels = {"", "一", "二", "三", "四", "五", "六", "日"};
        String[] parts = periodDays.split(",");
        StringBuilder sb = new StringBuilder("每週 ");
        boolean first = true;
        for (String p : parts) {
            try {
                int day = Integer.parseInt(p.trim());
                if (day >= 1 && day <= 7) {
                    if (!first) sb.append("、");
                    sb.append(labels[day]);
                    first = false;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return sb.toString();
    }
}
