package com.example.doingcheck.model;

public enum CheckinStatus {
    UNCHECKED,
    DONE,
    DONE_LATE,
    LEAVE;

    public boolean isCompleted() {
        return this == DONE || this == DONE_LATE;
    }

    public static CheckinStatus fromDbValue(String value) {
        if ("DONE".equalsIgnoreCase(value)) {
            return DONE;
        }
        if ("DONE_LATE".equalsIgnoreCase(value)) {
            return DONE_LATE;
        }
        if ("LEAVE".equalsIgnoreCase(value)) {
            return LEAVE;
        }
        return UNCHECKED;
    }

    public String toDbValue() {
        return name();
    }
}
