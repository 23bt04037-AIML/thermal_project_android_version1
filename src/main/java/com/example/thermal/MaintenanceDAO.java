package com.example.thermal;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

public class MaintenanceDAO {
    private static final Logger LOG = Logger.getLogger(MaintenanceDAO.class.getName());

    public static boolean createPendingFromResult(Result r) {
        if (r == null || "NORMAL".equalsIgnoreCase(r.getSeverity())) return false;
        PredictiveMaintenanceService.enrich(r);
        Connection conn = DatabaseManager.getConnection();
        if (conn == null) return false;
        String sql = "INSERT INTO maintenance_logs (detection_id,panel_id,priority,repair_status,action_taken,technician) VALUES (?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, r.getId() > 0 ? r.getId() : null);
            ps.setString(2, r.getPanelId());
            ps.setString(3, r.getMaintenancePriority());
            ps.setString(4, "PENDING");
            ps.setString(5, r.getRecommendation());
            ps.setString(6, "Unassigned");
            ps.executeUpdate();
            return true;
        } catch (SQLException e) { LOG.warning("createMaintenance: " + e.getMessage()); return false; }
    }

    public static List<MaintenanceRecord> getAllMaintenance() {
        List<MaintenanceRecord> list = new ArrayList<>();
        Connection conn = DatabaseManager.getConnection();
        if (conn == null) return list;
        String sql = "SELECT * FROM maintenance_logs ORDER BY created_at DESC LIMIT 500";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { LOG.warning("getAllMaintenance: " + e.getMessage()); }
        return list;
    }

    public static boolean updateStatus(int id, String status, String technician) {
        Connection conn = DatabaseManager.getConnection();
        if (conn == null) return false;
        String sql = "UPDATE maintenance_logs SET repair_status=?, technician=?, updated_at=CURRENT_TIMESTAMP WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, technician == null || technician.isBlank() ? "Unassigned" : technician.trim());
            ps.setInt(3, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { LOG.warning("updateStatus: " + e.getMessage()); return false; }
    }

    private static MaintenanceRecord map(ResultSet rs) throws SQLException {
        MaintenanceRecord m = new MaintenanceRecord();
        m.setId(rs.getInt("id"));
        m.setDetectionId(rs.getInt("detection_id"));
        m.setPanelId(rs.getString("panel_id"));
        m.setPriority(rs.getString("priority"));
        m.setRepairStatus(rs.getString("repair_status"));
        m.setActionTaken(rs.getString("action_taken"));
        m.setTechnician(rs.getString("technician"));
        Timestamp c = rs.getTimestamp("created_at");
        Timestamp u = rs.getTimestamp("updated_at");
        if (c != null) m.setCreatedAt(c.toLocalDateTime());
        if (u != null) m.setUpdatedAt(u.toLocalDateTime());
        return m;
    }
}
