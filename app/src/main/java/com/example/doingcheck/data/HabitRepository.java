package com.example.doingcheck.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import com.example.doingcheck.model.Category;
import com.example.doingcheck.model.CheckinStatus;
import com.example.doingcheck.model.Habit;
import com.example.doingcheck.util.DateUtils;
import com.example.doingcheck.util.StreakCalculator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Repository encapsulating all SQLiteDatabase CRUD & Cursor queries (Chapter 206).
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
            // Already exists: fetch existing id
            try (Cursor c = db.query(DoingCheckDbHelper.TABLE_CATEGORIES,
                    new String[]{"id"}, "name = ?", new String[]{trimmed}, null, null, null)) {
                if (c.moveToFirst()) {
                    id = c.getLong(0);
                }
            }
        }
        return id;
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

    // ==================== Habits CRUD ====================

    public long insertHabit(Habit habit, List<Long> categoryIds) {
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
            db.setTransactionSuccessful();
            Log.d(TAG, "Inserted habit id=" + habitId + ", name=" + habit.getName());
        } finally {
            db.endTransaction();
        }
        return habitId;
    }

    public void updateHabit(Habit habit, List<Long> categoryIds) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        habit.setUpdatedAt(System.currentTimeMillis());

        db.beginTransaction();
        try {
            ContentValues cv = toHabitContentValues(habit);
            db.update(DoingCheckDbHelper.TABLE_HABITS, cv, "id = ?", new String[]{String.valueOf(habit.getId())});
            replaceHabitCategories(db, habit.getId(), categoryIds);
            db.setTransactionSuccessful();
            Log.d(TAG, "Updated habit id=" + habit.getId());
        } finally {
            db.endTransaction();
        }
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
        cv.put("period_days", habit.getPeriodDays());
        cv.put("reason", habit.getReason());
        cv.put("is_paused", habit.isPaused() ? 1 : 0);
        cv.put("sort_order", habit.getSortOrder());
        cv.put("reminder_enabled", habit.isReminderEnabled() ? 1 : 0);
        cv.put("reminder_hour", habit.getReminderHour());
        cv.put("reminder_minute", habit.getReminderMinute());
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
        h.setPeriodDays(c.getString(c.getColumnIndexOrThrow("period_days")));
        h.setReason(c.getString(c.getColumnIndexOrThrow("reason")));
        h.setPaused(c.getInt(c.getColumnIndexOrThrow("is_paused")) == 1);
        h.setSortOrder(c.getInt(c.getColumnIndexOrThrow("sort_order")));
        h.setReminderEnabled(c.getInt(c.getColumnIndexOrThrow("reminder_enabled")) == 1);
        h.setReminderHour(c.getInt(c.getColumnIndexOrThrow("reminder_hour")));
        h.setReminderMinute(c.getInt(c.getColumnIndexOrThrow("reminder_minute")));
        h.setCreatedAt(c.getLong(c.getColumnIndexOrThrow("created_at")));
        h.setUpdatedAt(c.getLong(c.getColumnIndexOrThrow("updated_at")));
        return h;
    }

    private void populateTransientFields(Habit habit, String referenceDate) {
        habit.setCategories(getCategoriesForHabit(habit.getId()));
        Map<String, CheckinStatus> records = getRecordsMapForHabit(habit.getId());
        String today = DateUtils.today();
        habit.setCurrentStreak(StreakCalculator.calculateStreak(habit, records, today));
        habit.setStatusOnDate(records.getOrDefault(referenceDate, CheckinStatus.UNCHECKED));
    }

    // ==================== Check-in Records ====================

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
        ContentValues cv = new ContentValues();
        cv.put("habit_id", habitId);
        cv.put("record_date", dateStr);
        cv.put("status", status.toDbValue());
        cv.put("updated_at", System.currentTimeMillis());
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
                "SELECT COUNT(*) FROM " + DoingCheckDbHelper.TABLE_CHECKIN_RECORDS + " WHERE status = 'DONE'",
                null)) {
            if (c.moveToFirst()) return c.getInt(0);
        }
        return 0;
    }

    /**
     * Checks if at least one active habit was completed (DONE) on the given date,
     * used for week calendar strip indicator dots.
     */
    public int getDoneCountOnDate(String dateStr) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM " + DoingCheckDbHelper.TABLE_CHECKIN_RECORDS
                        + " WHERE record_date = ? AND status = 'DONE'",
                new String[]{dateStr})) {
            if (c.moveToFirst()) return c.getInt(0);
        }
        return 0;
    }
}
