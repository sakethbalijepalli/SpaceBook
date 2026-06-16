package com.spacebook.dto;

public class TimeSlot {
    private String startTime; // "HH:mm"
    private String endTime;   // "HH:mm"
    private boolean isAvailable;

    public TimeSlot() {}

    public TimeSlot(String startTime, String endTime, boolean isAvailable) {
        this.startTime = startTime;
        this.endTime = endTime;
        this.isAvailable = isAvailable;
    }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public boolean isIsAvailable() { return isAvailable; } // for standard Jackson serialization compatibility
    public boolean isAvailable() { return isAvailable; }
    public void setAvailable(boolean available) { isAvailable = available; }
}
