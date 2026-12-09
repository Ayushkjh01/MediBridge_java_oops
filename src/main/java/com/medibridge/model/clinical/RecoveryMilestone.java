package com.medibridge.model.clinical;

public class RecoveryMilestone {
    private final String id;
    private final String title;
    private final String timeframe;
    private final String description;
    private boolean completed;

    public RecoveryMilestone(String id, String title, String timeframe, String description, boolean completed) {
        this.id = id;
        this.title = title;
        this.timeframe = timeframe;
        this.description = description;
        this.completed = completed;
    }

    public void toggleCompleted() {
        this.completed = !this.completed;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getTimeframe() { return timeframe; }
    public String getDescription() { return description; }
    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }
}
