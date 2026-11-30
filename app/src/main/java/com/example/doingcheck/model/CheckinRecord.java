package com.example.doingcheck.model;

public class CheckinRecord {
    private long id;
    private long habitId;
    private String recordDate;
    private CheckinStatus status;
    private long updatedAt;

    public CheckinRecord(long id, long habitId, String recordDate, CheckinStatus status, long updatedAt) {
        this.id = id;
        this.habitId = habitId;
        this.recordDate = recordDate;
        this.status = status;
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

    public long getUpdatedAt() {
        return updatedAt;
    }
}
