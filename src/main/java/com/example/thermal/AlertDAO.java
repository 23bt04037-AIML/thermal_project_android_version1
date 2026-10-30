package com.example.thermal;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

public class AlertDAO {
    private static final Logger LOG = Logger.getLogger(AlertDAO.class.getName());

    public static boolean createAlertFromResult(Result r) {
        if (r == null || "NORMAL".equalsIgnoreCase(r.getSeverity())) return false;
        PredictiveMaintenanceService.enrich(r);
        Connection conn = DatabaseManager.getConnection();
        if (conn == null) return false;
        String sql = "INSERT INTO alerts (detection_id,panel_id,severity,message,resolved) VALUES (?,?,?,?,FALSE)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, r.getId() > 0 ? r.getId() : null);
            ps.setString(2, r.getPanelId());
            ps.setString(3, r.getSeverity());
            ps.setString(4, r.getAlertMessage());
            ps.executeUpdate();
            return true;
        } catch (SQLException e) { LOG.warning("createAlert: " + e.getMessage()); return false; }
    }

    public static List<AlertRecord> getAllAlerts() {
        List<AlertRecord> list = new ArrayList<>();
        Connection conn = DatabaseManager.getConnection();
        if (conn == null) return list;
        String sql = "SELECT * FROM alerts ORDER BY created_at DESC LIMIT 500";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { LOG.warning("getAllAlerts: " + e.getMessage()); }
        return list;
    }

    public static boolean markResolved(int id, boolean resolved) {
        Connection conn = DatabaseManager.getConnection();
        if (conn == null) return false;
        try (PreparedStatement ps = conn.prepareStatement("UPDATE alerts SET resolved=? WHERE id=?")) {
            ps.setBoolean(1, resolved);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { LOG.warning("markResolved: " + e.getMessage()); return false; }
    }

    private static AlertRecord map(ResultSet rs) throws SQLException {
        AlertRecord a = new AlertRecord();
        a.setId(rs.getInt("id"));
        a.setDetectionId(rs.getInt("detection_id"));
        a.setPanelId(rs.getString("panel_id"));
        a.setSeverity(rs.getString("severity"));
        a.setMessage(rs.getString("message"));
        a.setResolved(rs.getBoolean("resolved"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) a.setCreatedAt(ts.toLocalDateTime());
        return a;
    }
}
