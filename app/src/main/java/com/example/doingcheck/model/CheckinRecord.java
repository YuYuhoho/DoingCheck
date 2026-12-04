package com.example.doingcheck.model;

/**
 * Single check-in or leave record per habit per date (enforced by UNIQUE(habit_id, record_date)).
 */
public class CheckinRecord {
    private long id;
    private long habitId;
    private String recordDate;
    private CheckinStatus status;
    private long checkedAt;
    private long updatedAt;

    public CheckinRecord(long id, long habitId, String recordDate, CheckinStatus status,
                         long checkedAt, long updatedAt) {
        this.id = id;
        this.habitId = habitId;
        this.recordDate = recordDate;
        this.status = status;
        this.checkedAt = checkedAt;
        this.updatedAt = updatedAt;
    }

    public long getId() {
        return id;
    }

    public long getHabitId() {
        return habitId;
    }

    public String getRecordDate() {
        return recordDate;
    }

    public CheckinStatus getStatus() {
        return status;
    }

    public long getCheckedAt() {
        return checkedAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }
}
