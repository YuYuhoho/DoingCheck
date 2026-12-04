package com.example.doingcheck.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import com.example.doingcheck.model.Category;
import com.example.doingcheck.model.CheckinStatus;
import com.example.doingcheck.model.Habit;
import com.example.doingcheck.model.HabitReminder;
import com.example.doingcheck.model.HabitScheduleRule;
import com.example.doingcheck.util.DateUtils;
import com.example.doingcheck.util.StreakCalculator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Repository encapsulating all SQLiteDatabase CRUD & Cursor queries (Chapter 206, Strict 3NF).
 */
public class HabitRepository {
    private static final String TAG = "HabitRepository";
    private final DoingCheckDbHelper dbHelper;

    public HabitRepository(Context context) {
        this.dbHelper = new DoingCheckDbHelper(context);
    }

    // ==================== Categories ====================

    public List<Category> getAllCategories() {
        List<Category> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(DoingCheckDbHelper.TABLE_CATEGORIES,
                new String[]{"id", "name", "is_default"},
                null, null, null, null, "is_default DESC, id ASC")) {
            while (c.moveToNext()) {
                list.add(new Category(
                        c.getLong(0),
                        c.getString(1),
                        c.getInt(2) == 1
                ));
            }
        }
        return list;
    }

    public long addCategory(String name) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty()) return -1;
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", trimmed);
        cv.put("is_default", 0);
        long id = db.insertWithOnConflict(DoingCheckDbHelper.TABLE_CATEGORIES, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
        if (id == -1) {
            try (Cursor c = db.query(DoingCheckDbHelper.TABLE_CATEGORIES,
                    new String[]{"id"}, "name = ?", new String[]{trimmed}, null, null, null)) {
                if (c.moveToFirst()) {
                    id = c.getLong(0);
                }
            }
        }
        return id;
    }

    public boolean categoryNameExists(String name) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty()) return false;
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(DoingCheckDbHelper.TABLE_CATEGORIES,
                new String[]{"id"}, "name = ?", new String[]{trimmed}, null, null, null)) {
            return c.moveToFirst();
        }
    }

    /**
     * Deletes a custom category only (is_default = 0). Associated habit_categories rows
     * are cleaned up automatically via ON DELETE CASCADE without affecting habits.
     */
    public boolean deleteCustomCategory(long categoryId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rows = db.delete(DoingCheckDbHelper.TABLE_CATEGORIES,
                "id = ? AND is_default = 0",
                new String[]{String.valueOf(categoryId)});
        Log.d(TAG, "Deleted custom category id=" + categoryId + ", affected=" + rows);
        return rows > 0;
    }

    public Map<Long, Integer> getCategoryUsageCounts() {
        Map<Long, Integer> map = new HashMap<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT category_id, COUNT(*) FROM " + DoingCheckDbHelper.TABLE_HABIT_CATEGORIES
                + " GROUP BY category_id";
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                map.put(c.getLong(0), c.getInt(1));
            }
        }
        return map;
    }

    public List<Category> getCategoriesForHabit(long habitId) {
        List<Category> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT c.id, c.name, c.is_default FROM " + DoingCheckDbHelper.TABLE_CATEGORIES + " c "
                + "INNER JOIN " + DoingCheckDbHelper.TABLE_HABIT_CATEGORIES + " hc ON c.id = hc.category_id "
                + "WHERE hc.habit_id = ? ORDER BY c.id ASC";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(habitId)})) {
            while (c.moveToNext()) {
                list.add(new Category(c.getLong(0), c.getString(1), c.getInt(2) == 1));
            }
        }
        return list;
    }

    // ==================== Schedule Rules (3NF) ====================

    public List<HabitScheduleRule> getScheduleRulesForHabit(long habitId) {
        List<HabitScheduleRule> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(DoingCheckDbHelper.TABLE_HABIT_SCHEDULE_RULES,
                new String[]{"id", "habit_id", "day_value", "week_ordinal"},
                "habit_id = ?", new String[]{String.valueOf(habitId)},
                null, null, "week_ordinal ASC, day_value ASC")) {
            while (c.moveToNext()) {
                list.add(new HabitScheduleRule(
                        c.getLong(0),
                        c.getLong(1),
                        c.getInt(2),
                        c.getInt(3)
                ));
            }
        }
        return list;
    }

    // ==================== Reminders (3NF) ====================

    public List<HabitReminder> getRemindersForHabit(long habitId) {
        List<HabitReminder> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(DoingCheckDbHelper.TABLE_HABIT_REMINDERS,
                new String[]{"id", "habit_id", "hour", "minute", "is_enabled"},
                "habit_id = ?", new String[]{String.valueOf(habitId)},
                null, null, "hour ASC, minute ASC")) {
            while (c.moveToNext()) {
                list.add(new HabitReminder(
                        c.getLong(0),
                        c.getLong(1),
                        c.getInt(2),
                        c.getInt(3),
                        c.getInt(4) == 1
                ));
            }
        }
        return list;
    }

    public HabitReminder getReminderById(long reminderId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(DoingCheckDbHelper.TABLE_HABIT_REMINDERS,
                new String[]{"id", "habit_id", "hour", "minute", "is_enabled"},
                "id = ?", new String[]{String.valueOf(reminderId)},
                null, null, null)) {
            if (c.moveToFirst()) {
                return new HabitReminder(
                        c.getLong(0),
                        c.getLong(1),
                        c.getInt(2),
                        c.getInt(3),
                        c.getInt(4) == 1
                );
            }
        }
        return null;
    }

    // ==================== Habits CRUD ====================

    public long insertHabit(
            Habit habit,
            List<Long> categoryIds,
            List<HabitScheduleRule> scheduleRules,
            List<HabitReminder> reminders
    ) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        habit.setCreatedAt(now);
        habit.setUpdatedAt(now);

        db.beginTransaction();
        long habitId = -1;
        try {
            ContentValues cv = toHabitContentValues(habit);
            cv.put("created_at", now);
            habitId = db.insertOrThrow(DoingCheckDbHelper.TABLE_HABITS, null, cv);
            habit.setId(habitId);
            replaceHabitCategories(db, habitId, categoryIds);
            replaceHabitScheduleRules(db, habitId, scheduleRules);
            replaceHabitReminders(db, habitId, reminders);
            db.setTransactionSuccessful();
            Log.d(TAG, "Inserted habit id=" + habitId + ", name=" + habit.getName());
        } finally {
            db.endTransaction();
        }
        habit.setScheduleRules(getScheduleRulesForHabit(habitId));
        habit.setReminders(getRemindersForHabit(habitId));
        return habitId;
    }

    public void updateHabit(
            Habit habit,
            List<Long> categoryIds,
            List<HabitScheduleRule> scheduleRules,
            List<HabitReminder> reminders
    ) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        habit.setUpdatedAt(System.currentTimeMillis());

        db.beginTransaction();
        try {
            ContentValues cv = toHabitContentValues(habit);
            db.update(DoingCheckDbHelper.TABLE_HABITS, cv, "id = ?", new String[]{String.valueOf(habit.getId())});
            replaceHabitCategories(db, habit.getId(), categoryIds);
            replaceHabitScheduleRules(db, habit.getId(), scheduleRules);
            replaceHabitReminders(db, habit.getId(), reminders);
            db.setTransactionSuccessful();
            Log.d(TAG, "Updated habit id=" + habit.getId());
        } finally {
            db.endTransaction();
        }
        habit.setScheduleRules(getScheduleRulesForHabit(habit.getId()));
        habit.setReminders(getRemindersForHabit(habit.getId()));
    }

    public void deleteHabit(long habitId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(DoingCheckDbHelper.TABLE_HABITS, "id = ?", new String[]{String.valueOf(habitId)});
        Log.d(TAG, "Deleted habit id=" + habitId);
    }

    private ContentValues toHabitContentValues(Habit habit) {
        ContentValues cv = new ContentValues();
        cv.put("name", habit.getName());
        cv.put("since_date", habit.getSinceDate());
        cv.put("period_type", habit.getPeriodType());
        cv.put("schedule_mode", habit.getScheduleMode());
        if (habit.hasTargetTime()) {
            cv.put("target_hour", habit.getTargetHour());
            cv.put("target_minute", habit.getTargetMinute());
        } else {
            cv.putNull("target_hour");
            cv.putNull("target_minute");
        }
        cv.put("reason", habit.getReason());
        cv.put("is_paused", habit.isPaused() ? 1 : 0);
        cv.put("sort_order", habit.getSortOrder());
        cv.put("reminder_enabled", habit.isReminderEnabled() ? 1 : 0);
        cv.put("updated_at", habit.getUpdatedAt());
        return cv;
    }

    private void replaceHabitCategories(SQLiteDatabase db, long habitId, List<Long> categoryIds) {
        db.delete(DoingCheckDbHelper.TABLE_HABIT_CATEGORIES, "habit_id = ?", new String[]{String.valueOf(habitId)});
        if (categoryIds == null) return;
        for (Long catId : categoryIds) {
            if (catId == null || catId <= 0) continue;
            ContentValues cv = new ContentValues();
            cv.put("habit_id", habitId);
            cv.put("category_id", catId);
            db.insertWithOnConflict(DoingCheckDbHelper.TABLE_HABIT_CATEGORIES, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
        }
    }

    private void replaceHabitScheduleRules(SQLiteDatabase db, long habitId, List<HabitScheduleRule> rules) {
        db.delete(DoingCheckDbHelper.TABLE_HABIT_SCHEDULE_RULES, "habit_id = ?", new String[]{String.valueOf(habitId)});
        if (rules == null) return;
        for (HabitScheduleRule r : rules) {
            if (r == null) continue;
            ContentValues cv = new ContentValues();
            cv.put("habit_id", habitId);
            cv.put("day_value", r.getDayValue());
            cv.put("week_ordinal", r.getWeekOrdinal());
            db.insertWithOnConflict(DoingCheckDbHelper.TABLE_HABIT_SCHEDULE_RULES, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
        }
    }

    private void replaceHabitReminders(SQLiteDatabase db, long habitId, List<HabitReminder> reminders) {
        db.delete(DoingCheckDbHelper.TABLE_HABIT_REMINDERS, "habit_id = ?", new String[]{String.valueOf(habitId)});
        if (reminders == null) return;
        for (HabitReminder r : reminders) {
            if (r == null) continue;
            ContentValues cv = new ContentValues();
            cv.put("habit_id", habitId);
            cv.put("hour", r.getHour());
            cv.put("minute", r.getMinute());
            cv.put("is_enabled", r.isEnabled() ? 1 : 0);
            db.insertWithOnConflict(DoingCheckDbHelper.TABLE_HABIT_REMINDERS, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
        }
    }

    public Habit getHabitById(long habitId, String referenceDate) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Habit habit = null;
        try (Cursor c = db.query(DoingCheckDbHelper.TABLE_HABITS, null,
                "id = ?", new String[]{String.valueOf(habitId)}, null, null, null)) {
            if (c.moveToFirst()) {
                habit = readHabitFromCursor(c);
            }
        }
        if (habit != null) {
            populateTransientFields(habit, referenceDate);
        }
        return habit;
    }

    public List<Habit> getAllHabits(String referenceDate) {
        List<Habit> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(DoingCheckDbHelper.TABLE_HABITS, null,
                null, null, null, null, "is_paused ASC, sort_order ASC, id DESC")) {
            while (c.moveToNext()) {
                Habit h = readHabitFromCursor(c);
                populateTransientFields(h, referenceDate);
                list.add(h);
            }
        }
        return list;
    }

    public List<Habit> getHabitsForDate(String dateStr) {
        List<Habit> all = getAllHabits(dateStr);
        List<Habit> result = new ArrayList<>();
        for (Habit h : all) {
            if (!h.isPaused() && StreakCalculator.isScheduledOn(h, dateStr)) {
                result.add(h);
            }
        }
        return result;
    }

    public List<Habit> getFilteredAndSortedHabits(long categoryIdFilter, boolean includePaused, int sortOption) {
        String today = DateUtils.today();
        List<Habit> all = getAllHabits(today);
        List<Habit> filtered = new ArrayList<>();

        for (Habit h : all) {
            if (!includePaused && h.isPaused()) {
                continue;
            }
            if (categoryIdFilter > 0) {
                boolean matched = false;
                for (Category cat : h.getCategories()) {
                    if (cat.getId() == categoryIdFilter) {
                        matched = true;
                        break;
                    }
                }
                if (!matched) continue;
            }
            filtered.add(h);
        }

        if (sortOption == 1) {
            Collections.sort(filtered, (a, b) -> Integer.compare(b.getCurrentStreak(), a.getCurrentStreak()));
        } else if (sortOption == 2) {
            Collections.sort(filtered, Comparator.comparing(h -> h.getName().toLowerCase()));
        }
        return filtered;
    }

    public int getHabitCount() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + DoingCheckDbHelper.TABLE_HABITS, null)) {
            if (c.moveToFirst()) return c.getInt(0);
        }
        return 0;
    }

    private Habit readHabitFromCursor(Cursor c) {
        Habit h = new Habit();
        h.setId(c.getLong(c.getColumnIndexOrThrow("id")));
        h.setName(c.getString(c.getColumnIndexOrThrow("name")));
        h.setSinceDate(c.getString(c.getColumnIndexOrThrow("since_date")));
        h.setPeriodType(c.getString(c.getColumnIndexOrThrow("period_type")));
        h.setScheduleMode(c.getString(c.getColumnIndexOrThrow("schedule_mode")));
        int thIdx = c.getColumnIndexOrThrow("target_hour");
        int tmIdx = c.getColumnIndexOrThrow("target_minute");
        if (!c.isNull(thIdx) && !c.isNull(tmIdx)) {
            h.setTargetTime(c.getInt(thIdx), c.getInt(tmIdx));
        } else {
            h.clearTargetTime();
        }
        h.setReason(c.getString(c.getColumnIndexOrThrow("reason")));
        h.setPaused(c.getInt(c.getColumnIndexOrThrow("is_paused")) == 1);
        h.setSortOrder(c.getInt(c.getColumnIndexOrThrow("sort_order")));
        h.setReminderEnabled(c.getInt(c.getColumnIndexOrThrow("reminder_enabled")) == 1);
        h.setCreatedAt(c.getLong(c.getColumnIndexOrThrow("created_at")));
        h.setUpdatedAt(c.getLong(c.getColumnIndexOrThrow("updated_at")));
        return h;
    }

    private void populateTransientFields(Habit habit, String referenceDate) {
        habit.setScheduleRules(getScheduleRulesForHabit(habit.getId()));
        habit.setReminders(getRemindersForHabit(habit.getId()));
        habit.setCategories(getCategoriesForHabit(habit.getId()));
        Map<String, CheckinStatus> records = getRecordsMapForHabit(habit.getId());
        String today = DateUtils.today();
        habit.setCurrentStreak(StreakCalculator.calculateStreak(habit, records, today));
        habit.setStatusOnDate(records.getOrDefault(referenceDate, CheckinStatus.UNCHECKED));
    }

    // ==================== Check-in Records (Strictly 1 per habit per day) ====================

    public Map<String, CheckinStatus> getRecordsMapForHabit(long habitId) {
        Map<String, CheckinStatus> map = new HashMap<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(DoingCheckDbHelper.TABLE_CHECKIN_RECORDS,
                new String[]{"record_date", "status"},
                "habit_id = ?", new String[]{String.valueOf(habitId)}, null, null, null)) {
            while (c.moveToNext()) {
                map.put(c.getString(0), CheckinStatus.fromDbValue(c.getString(1)));
            }
        }
        return map;
    }

    public void setCheckinStatus(long habitId, String dateStr, CheckinStatus status) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        if (status == null || status == CheckinStatus.UNCHECKED) {
            db.delete(DoingCheckDbHelper.TABLE_CHECKIN_RECORDS,
                    "habit_id = ? AND record_date = ?",
                    new String[]{String.valueOf(habitId), dateStr});
            Log.d(TAG, "Cleared checkin habitId=" + habitId + " date=" + dateStr);
            return;
        }
        long now = System.currentTimeMillis();
        ContentValues cv = new ContentValues();
        cv.put("habit_id", habitId);
        cv.put("record_date", dateStr);
        cv.put("status", status.toDbValue());
        cv.put("checked_at", now);
        cv.put("updated_at", now);
        db.insertWithOnConflict(DoingCheckDbHelper.TABLE_CHECKIN_RECORDS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        Log.d(TAG, "Set checkin habitId=" + habitId + " date=" + dateStr + " status=" + status);
    }

    public CheckinStatus getStatusOnDate(long habitId, String dateStr) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(DoingCheckDbHelper.TABLE_CHECKIN_RECORDS,
                new String[]{"status"},
                "habit_id = ? AND record_date = ?",
                new String[]{String.valueOf(habitId), dateStr}, null, null, null)) {
            if (c.moveToFirst()) {
                return CheckinStatus.fromDbValue(c.getString(0));
            }
        }
        return CheckinStatus.UNCHECKED;
    }

    public int getTotalDoneCount() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM " + DoingCheckDbHelper.TABLE_CHECKIN_RECORDS
                        + " WHERE status IN ('DONE', 'DONE_LATE')",
                null)) {
            if (c.moveToFirst()) return c.getInt(0);
        }
        return 0;
    }

    public int getDoneCountOnDate(String dateStr) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM " + DoingCheckDbHelper.TABLE_CHECKIN_RECORDS
                        + " WHERE record_date = ? AND status IN ('DONE', 'DONE_LATE')",
                new String[]{dateStr})) {
            if (c.moveToFirst()) return c.getInt(0);
        }
        return 0;
    }
}
