package com.example.doingcheck.model;

public enum CheckinStatus {
    UNCHECKED,
    DONE,
    LEAVE;

    public static CheckinStatus fromDbValue(String value) {
        if ("DONE".equalsIgnoreCase(value)) {
            return DONE;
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
