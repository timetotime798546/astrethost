package com.taskpulse.app;

import org.json.JSONObject;

public class TaskModel {
    private String recordId;
    private String title;
    private String category;
    private String priority;
    private double points;
    private boolean completed;
    private String dueDate;

    public TaskModel(String recordId, String title, String category, String priority, double points, boolean completed, String dueDate) {
        this.recordId = recordId;
        this.title = title;
        this.category = category;
        this.priority = priority;
        this.points = points;
        this.completed = completed;
        this.dueDate = dueDate;
    }

    public static TaskModel fromJsonRecord(JSONObject record) {
        try {
            String id = record.optString("id", "");
            JSONObject data = record.optJSONObject("data");
            if (data == null) {
                data = new JSONObject();
            }

            String title = data.optString("title", "Untitled Task");
            String category = data.optString("category", "General");
            String priority = data.optString("priority", "Medium");
            double points = data.optDouble("points", 10.0);
            boolean completed = data.optBoolean("completed", false);
            String dueDate = data.optString("due_date", "Today");

            return new TaskModel(id, title, category, priority, points, completed, dueDate);
        } catch (Exception e) {
            return null;
        }
    }

    public JSONObject toJsonObject() {
        JSONObject data = new JSONObject();
        try {
            data.put("title", title);
            data.put("category", category);
            data.put("priority", priority);
            data.put("points", points);
            data.put("completed", completed);
            data.put("due_date", dueDate);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return data;
    }

    public String getRecordId() { return recordId; }
    public String getTitle() { return title; }
    public String getCategory() { return category; }
    public String getPriority() { return priority; }
    public double getPoints() { return points; }
    public boolean isCompleted() { return completed; }
    public String getDueDate() { return dueDate; }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }
}