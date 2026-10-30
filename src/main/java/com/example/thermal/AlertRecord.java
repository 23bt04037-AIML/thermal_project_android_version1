package com.example.thermal;

import java.time.LocalDateTime;

public class AlertRecord {
    private int id;
    private int detectionId;
    private String panelId;
    private String severity;
    private String message;
    private boolean resolved;
    private LocalDateTime createdAt;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getDetectionId() { return detectionId; }
    public void setDetectionId(int detectionId) { this.detectionId = detectionId; }
    public String getPanelId() { return panelId; }
    public void setPanelId(String panelId) { this.panelId = panelId; }
    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public boolean isResolved() { return resolved; }
    public void setResolved(boolean resolved) { this.resolved = resolved; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
