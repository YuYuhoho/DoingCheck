package com.example.doingcheck.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.example.doingcheck.R;

/**
 * Native SQLiteOpenHelper (Chapter 206: SQLiteDatabase & SQL DDL/CRUD).
 * Schema v2 (Strict 3NF — 6 normalized tables):
 * 1. habits: core habit info, period_type (DAILY/WEEKLY/MONTHLY), schedule_mode (FIXED/NTH_WEEKDAY),
 *    nullable target_hour/target_minute (NULL = 不定時 default; non-NULL = explicit target time)
 * 2. habit_schedule_rules: 1:N atomic schedule rule rows (eliminates CSV 1NF violation)
 * 3. habit_reminders: 1:N atomic daily reminder time slots
 * 4. categories: tag catalog
 * 5. habit_categories: M:N mapping between habits and categories
 * 6. checkin_records: strictly enforces UNIQUE(habit_id, record_date) with DONE / DONE_LATE / LEAVE
 */
public class DoingCheckDbHelper extends SQLiteOpenHelper {
    private static final String TAG = "DoingCheckDbHelper";
    public static final String DB_NAME = "doing_check.db";
    public static final int DB_VERSION = 2;

    public static final String TABLE_HABITS = "habits";
    public static final String TABLE_HABIT_SCHEDULE_RULES = "habit_schedule_rules";
    public static final String TABLE_HABIT_REMINDERS = "habit_reminders";
    public static final String TABLE_CATEGORIES = "categories";
    public static final String TABLE_HABIT_CATEGORIES = "habit_categories";
    public static final String TABLE_CHECKIN_RECORDS = "checkin_records";

    private final Context appContext;

    public DoingCheckDbHelper(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
        this.appContext = context.getApplicationContext();
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_HABITS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "name TEXT NOT NULL,"
                + "since_date TEXT NOT NULL,"
                + "period_type TEXT NOT NULL DEFAULT 'DAILY' "
                + "CHECK (period_type IN ('DAILY', 'WEEKLY', 'MONTHLY')),"
                + "schedule_mode TEXT NOT NULL DEFAULT 'FIXED' "
                + "CHECK (schedule_mode IN ('FIXED', 'NTH_WEEKDAY')),"
                + "target_hour INTEGER,"
                + "target_minute INTEGER,"
                + "reason TEXT NOT NULL DEFAULT '',"
                + "is_paused INTEGER NOT NULL DEFAULT 0 CHECK (is_paused IN (0, 1)),"
                + "sort_order INTEGER NOT NULL DEFAULT 0,"
                + "reminder_enabled INTEGER NOT NULL DEFAULT 0 CHECK (reminder_enabled IN (0, 1)),"
                + "created_at INTEGER NOT NULL,"
                + "updated_at INTEGER NOT NULL,"
                + "CHECK ((target_hour IS NULL AND target_minute IS NULL) "
                + "OR (target_hour BETWEEN 0 AND 23 AND target_minute BETWEEN 0 AND 59))"
                + ");");

        db.execSQL("CREATE TABLE " + TABLE_HABIT_SCHEDULE_RULES + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "habit_id INTEGER NOT NULL,"
                + "day_value INTEGER NOT NULL CHECK (day_value BETWEEN 1 AND 31),"
                + "week_ordinal INTEGER NOT NULL DEFAULT 0 CHECK (week_ordinal IN (-1, 0, 1, 2, 3, 4)),"
                + "UNIQUE (habit_id, week_ordinal, day_value),"
                + "FOREIGN KEY (habit_id) REFERENCES " + TABLE_HABITS + "(id) ON DELETE CASCADE"
                + ");");
        db.execSQL("CREATE INDEX idx_schedule_rules_habit ON " + TABLE_HABIT_SCHEDULE_RULES + "(habit_id);");

        db.execSQL("CREATE TABLE " + TABLE_HABIT_REMINDERS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "habit_id INTEGER NOT NULL,"
                + "hour INTEGER NOT NULL CHECK (hour BETWEEN 0 AND 23),"
                + "minute INTEGER NOT NULL CHECK (minute BETWEEN 0 AND 59),"
                + "is_enabled INTEGER NOT NULL DEFAULT 1 CHECK (is_enabled IN (0, 1)),"
                + "UNIQUE (habit_id, hour, minute),"
                + "FOREIGN KEY (habit_id) REFERENCES " + TABLE_HABITS + "(id) ON DELETE CASCADE"
                + ");");
        db.execSQL("CREATE INDEX idx_reminders_habit ON " + TABLE_HABIT_REMINDERS + "(habit_id);");

        db.execSQL("CREATE TABLE " + TABLE_CATEGORIES + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "name TEXT NOT NULL UNIQUE,"
                + "is_default INTEGER NOT NULL DEFAULT 0 CHECK (is_default IN (0, 1))"
                + ");");

        db.execSQL("CREATE TABLE " + TABLE_HABIT_CATEGORIES + " ("
                + "habit_id INTEGER NOT NULL,"
                + "category_id INTEGER NOT NULL,"
                + "PRIMARY KEY (habit_id, category_id),"
                + "FOREIGN KEY (habit_id) REFERENCES " + TABLE_HABITS + "(id) ON DELETE CASCADE,"
                + "FOREIGN KEY (category_id) REFERENCES " + TABLE_CATEGORIES + "(id) ON DELETE CASCADE"
                + ");");

        db.execSQL("CREATE TABLE " + TABLE_CHECKIN_RECORDS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "habit_id INTEGER NOT NULL,"
                + "record_date TEXT NOT NULL,"
                + "status TEXT NOT NULL CHECK (status IN ('DONE', 'DONE_LATE', 'LEAVE')),"
                + "checked_at INTEGER NOT NULL,"
                + "updated_at INTEGER NOT NULL,"
                + "UNIQUE (habit_id, record_date),"
                + "FOREIGN KEY (habit_id) REFERENCES " + TABLE_HABITS + "(id) ON DELETE CASCADE"
                + ");");
        db.execSQL("CREATE INDEX idx_checkin_date_status ON " + TABLE_CHECKIN_RECORDS + "(record_date, status);");

        seedDefaultCategories(db);
        Log.i(TAG, "Database v" + DB_VERSION + " (Strict 3NF, 6 tables) created and seeded.");
    }

    private void seedDefaultCategories(SQLiteDatabase db) {
        String[] defaults = appContext.getResources().getStringArray(R.array.default_categories);
        for (String name : defaults) {
            ContentValues cv = new ContentValues();
            cv.put("name", name);
            cv.put("is_default", 1);
            db.insertWithOnConflict(TABLE_CATEGORIES, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        Log.w(TAG, "Upgrading database from v" + oldVersion + " to v" + newVersion + " (dev clean rebuild).");
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CHECKIN_RECORDS + ";");
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_HABIT_CATEGORIES + ";");
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_HABIT_REMINDERS + ";");
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_HABIT_SCHEDULE_RULES + ";");
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CATEGORIES + ";");
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_HABITS + ";");
        onCreate(db);
    }
}
