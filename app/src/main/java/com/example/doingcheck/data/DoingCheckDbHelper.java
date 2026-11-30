package com.example.doingcheck.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.example.doingcheck.R;

/**
 * Native SQLiteOpenHelper (Chapter 206: SQLiteDatabase & SQL DDL/CRUD).
 */
public class DoingCheckDbHelper extends SQLiteOpenHelper {
    private static final String TAG = "DoingCheckDbHelper";
    public static final String DB_NAME = "doing_check.db";
    public static final int DB_VERSION = 1;

    public static final String TABLE_HABITS = "habits";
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
                + "period_type TEXT NOT NULL,"
                + "period_days TEXT,"
                + "reason TEXT,"
                + "is_paused INTEGER NOT NULL DEFAULT 0,"
                + "sort_order INTEGER NOT NULL DEFAULT 0,"
                + "reminder_enabled INTEGER NOT NULL DEFAULT 0,"
                + "reminder_hour INTEGER DEFAULT 9,"
                + "reminder_minute INTEGER DEFAULT 0,"
                + "created_at INTEGER NOT NULL,"
                + "updated_at INTEGER NOT NULL"
                + ");");

        db.execSQL("CREATE TABLE " + TABLE_CATEGORIES + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "name TEXT NOT NULL UNIQUE,"
                + "is_default INTEGER NOT NULL DEFAULT 0"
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
                + "status TEXT NOT NULL,"
                + "updated_at INTEGER NOT NULL,"
                + "UNIQUE (habit_id, record_date),"
                + "FOREIGN KEY (habit_id) REFERENCES " + TABLE_HABITS + "(id) ON DELETE CASCADE"
                + ");");

        seedDefaultCategories(db);
        Log.i(TAG, "Database created and default categories seeded.");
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
        // Future schema migrations go here
    }
}
