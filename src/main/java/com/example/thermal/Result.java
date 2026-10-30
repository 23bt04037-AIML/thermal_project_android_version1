package com.example.thermal;

import java.time.LocalDateTime;

public class Result {
    private int id;
    private String status; // NORMAL / FAULT
    private double temperature;
    private LocalDateTime time;
    private String panelId;
    private double anomalyScore;
    private String severity;
    private double maxTemperature;
    private double avgTemperature;
    private double hotspotIntensity;
    private double thermalGradient;
    private double stdTemperature;
    private String filename;
    private java.util.List<Detection> detections = new java.util.ArrayList<>();
    private int faultCount;
    private String primaryFaultType;

    // Next-semester upgrade fields
    private String locationSummary = "Not available";
    private String recommendation = "No recommendation available.";
    private String maintenancePriority = "LOW";
    private String alertMessage = "";
    private double riskScore = 0.0;
    private String predictionSource = "unknown";
    private String repairStatus = "PENDING";
    private String annotatedImagePath = "";
    private String heatmapImagePath = "";
    private String classesStr = "";

    public Result() {}

    public Result(String status, double temperature, LocalDateTime time, String panelId) {
        this.status = status;
        this.temperature = temperature;
        this.time = time;
        this.panelId = panelId;
        this.filename = "";
        this.anomalyScore = 0.0;
        this.severity = "NORMAL";
        this.maxTemperature = temperature;
        this.faultCount = 0;
        this.primaryFaultType = "None";
    }

    public Result(String status, double temperature, LocalDateTime time, String panelId, double anomalyScore) {
        this.status = status;
        this.temperature = temperature;
        this.time = time;
        this.panelId = panelId;
        this.filename = "";
        this.anomalyScore = anomalyScore;
        this.severity = "NORMAL";
        this.maxTemperature = temperature;
        this.faultCount = 0;
        this.primaryFaultType = "None";
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status != null ? status : "NORMAL"; }

    public double getTemperature() { return temperature; }
    public void setTemperature(double temperature) { this.temperature = temperature; }

    public LocalDateTime getTime() { return time; }
    public void setTime(LocalDateTime time) { this.time = time; }

    public String getPanelId() { return panelId; }
    public void setPanelId(String panelId) { this.panelId = panelId != null ? panelId : ""; }

    public double getAnomalyScore() { return anomalyScore; }
    public void setAnomalyScore(double anomalyScore) { this.anomalyScore = anomalyScore; }

    public String getSeverity() { return severity != null ? severity : "NORMAL"; }
    public void setSeverity(String severity) { this.severity = severity != null ? severity : "NORMAL"; }

    public double getMaxTemperature() { return maxTemperature; }
    public void setMaxTemperature(double maxTemperature) { this.maxTemperature = maxTemperature; }

    public double getAvgTemperature() { return avgTemperature; }
    public void setAvgTemperature(double avgTemperature) { this.avgTemperature = avgTemperature; }

    public double getHotspotIntensity() { return hotspotIntensity; }
    public void setHotspotIntensity(double hotspotIntensity) { this.hotspotIntensity = hotspotIntensity; }

    public double getThermalGradient() { return thermalGradient; }
    public void setThermalGradient(double thermalGradient) { this.thermalGradient = thermalGradient; }

    public double getStdTemperature() { return stdTemperature; }
    public void setStdTemperature(double stdTemperature) { this.stdTemperature = stdTemperature; }

    public String getFilename() { return filename != null ? filename : ""; }
    public void setFilename(String filename) { this.filename = filename != null ? filename : ""; }

    public java.util.List<Detection> getDetections() { return detections; }
    public void setDetections(java.util.List<Detection> detections) { this.detections = detections != null ? detections : new java.util.ArrayList<>(); }

    public int getFaultCount() { return faultCount; }
    public void setFaultCount(int faultCount) { this.faultCount = faultCount; }

    public String getPrimaryFaultType() { return primaryFaultType != null ? primaryFaultType : "None"; }
    public void setPrimaryFaultType(String primaryFaultType) { this.primaryFaultType = primaryFaultType != null ? primaryFaultType : "None"; }

    public String getDetectedClassesSummary() {
        if (classesStr != null && !classesStr.isEmpty()) return classesStr;
        if (detections == null || detections.isEmpty()) return "None";
        return detections.stream().map(d -> d.getClassName()).distinct()
                         .collect(java.util.stream.Collectors.joining(", "));
    }

    public String getClassesStr() { return classesStr != null ? classesStr : ""; }
    public void setClassesStr(String classesStr) { this.classesStr = classesStr != null ? classesStr : ""; }

    public String getAnnotatedImagePath() { return annotatedImagePath != null ? annotatedImagePath : ""; }
    public void setAnnotatedImagePath(String path) { this.annotatedImagePath = path != null ? path : ""; }

    public String getHeatmapImagePath() { return heatmapImagePath != null ? heatmapImagePath : ""; }
    public void setHeatmapImagePath(String path) { this.heatmapImagePath = path != null ? path : ""; }

    public String getLocationSummary() { return locationSummary != null ? locationSummary : "Not available"; }
    public void setLocationSummary(String locationSummary) { this.locationSummary = locationSummary != null ? locationSummary : "Not available"; }

    public String getRecommendation() { return recommendation != null ? recommendation : "No recommendation available."; }
    public void setRecommendation(String recommendation) { this.recommendation = recommendation != null ? recommendation : "No recommendation available."; }

    public String getMaintenancePriority() { return maintenancePriority != null ? maintenancePriority : "LOW"; }
    public void setMaintenancePriority(String maintenancePriority) { this.maintenancePriority = maintenancePriority != null ? maintenancePriority : "LOW"; }

    public String getAlertMessage() { return alertMessage != null ? alertMessage : ""; }
    public void setAlertMessage(String alertMessage) { this.alertMessage = alertMessage != null ? alertMessage : ""; }

    public double getRiskScore() { return riskScore; }
    public void setRiskScore(double riskScore) { this.riskScore = riskScore; }

    public String getPredictionSource() { return predictionSource != null ? predictionSource : "unknown"; }
    public void setPredictionSource(String predictionSource) { this.predictionSource = predictionSource != null ? predictionSource : "unknown"; }

    public String getRepairStatus() { return repairStatus != null ? repairStatus : "PENDING"; }
    public void setRepairStatus(String repairStatus) { this.repairStatus = repairStatus != null ? repairStatus : "PENDING"; }
}
