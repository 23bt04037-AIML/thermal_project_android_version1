package com.example.thermal;

/**
 * Simple rule-based predictive maintenance layer on top of YOLO/thermal detection.
 * This converts model outputs into risk, maintenance priority, and recommended action.
 */
public class PredictiveMaintenanceService {

    public static void enrich(Result r) {
        if (r == null) return;
        String severity = r.getSeverity().toUpperCase();
        String primary = r.getPrimaryFaultType().toLowerCase();
        double tempRisk = Math.min(1.0, Math.max(0.0, (r.getMaxTemperature() - 120.0) / 120.0));
        double confRisk = Math.min(1.0, Math.max(0.0, r.getAnomalyScore()));
        double faultRisk = Math.min(1.0, r.getFaultCount() / 3.0);
        double base = switch (severity) {
            case "CRITICAL" -> 0.75;
            case "WARNING" -> 0.45;
            default -> 0.10;
        };
        double risk = Math.min(1.0, (base * 0.45) + (tempRisk * 0.25) + (confRisk * 0.20) + (faultRisk * 0.10));
        r.setRiskScore(risk);

        String priority;
        if (risk >= 0.70 || "CRITICAL".equals(severity)) priority = "CRITICAL";
        else if (risk >= 0.45 || "WARNING".equals(severity)) priority = "HIGH";
        else if (risk >= 0.25) priority = "MEDIUM";
        else priority = "LOW";
        r.setMaintenancePriority(priority);

        String recommendation;
        if ("NORMAL".equals(severity)) {
            recommendation = "Panel is currently normal. Continue routine inspection and keep thermal history for trend analysis.";
        } else if (primary.contains("loose")) {
            recommendation = "Loose connection suspected. Isolate the panel safely, tighten terminal connections, and re-scan after repair.";
        } else if (primary.contains("breaker")) {
            recommendation = "Breaker abnormality suspected. Inspect breaker load, contact condition, and replace faulty breaker if heating remains.";
        } else if (primary.contains("hotspot") || primary.contains("overheat")) {
            recommendation = "Hotspot/overheating detected. Schedule urgent maintenance, check load imbalance, cable insulation, and terminal resistance.";
        } else {
            recommendation = "Thermal anomaly detected. Perform manual inspection and compare with previous scan before returning panel to service.";
        }
        r.setRecommendation(recommendation);

        if (!"NORMAL".equals(severity)) {
            r.setAlertMessage("Alert: " + severity + " fault in panel " + r.getPanelId() +
                    " | Fault: " + r.getPrimaryFaultType() +
                    " | Risk: " + String.format("%.0f%%", risk * 100) +
                    " | Priority: " + priority);
        } else {
            r.setAlertMessage("No alert generated. Panel is normal.");
        }
    }
}
