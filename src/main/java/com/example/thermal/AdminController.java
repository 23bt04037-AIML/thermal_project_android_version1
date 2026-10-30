package com.example.thermal;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class AdminController {

    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, Integer> userIdCol;
    @FXML private TableColumn<User, String> userNameCol;
    @FXML private TableColumn<User, String> userRoleCol;
    @FXML private TableColumn<User, String> userCreatedCol;
    @FXML private TableColumn<User, String> userLastLoginCol;
    @FXML private TextField newUsername;
    @FXML private PasswordField newPassword;
    @FXML private ComboBox<String> newRole;
    @FXML private Label userMsg;

    @FXML private TableView<Result> detectionsTable;
    @FXML private TableColumn<Result, String> detPanelCol;
    @FXML private TableColumn<Result, String> detFileCol;
    @FXML private TableColumn<Result, String> detSevCol;
    @FXML private TableColumn<Result, Integer> detFaultCol;
    @FXML private TableColumn<Result, String> detPrimaryCol;
    @FXML private TableColumn<Result, String> detTimeCol;
    @FXML private TextField detSearchField;
    @FXML private ComboBox<String> detSeverityFilter;
    @FXML private Label adminAnalyticsLabel;

    @FXML private TableView<AlertRecord> alertsTable;
    @FXML private TableColumn<AlertRecord, String> alertPanelCol;
    @FXML private TableColumn<AlertRecord, String> alertSeverityCol;
    @FXML private TableColumn<AlertRecord, String> alertMessageCol;
    @FXML private TableColumn<AlertRecord, String> alertResolvedCol;
    @FXML private TableColumn<AlertRecord, String> alertTimeCol;

    @FXML private TableView<MaintenanceRecord> maintenanceTable;
    @FXML private TableColumn<MaintenanceRecord, String> maintPanelCol;
    @FXML private TableColumn<MaintenanceRecord, String> maintPriorityCol;
    @FXML private TableColumn<MaintenanceRecord, String> maintStatusCol;
    @FXML private TableColumn<MaintenanceRecord, String> maintActionCol;
    @FXML private TableColumn<MaintenanceRecord, String> maintTechCol;
    @FXML private TableColumn<MaintenanceRecord, String> maintTimeCol;
    @FXML private ComboBox<String> maintenanceStatusBox;
    @FXML private TextField technicianField;

    private final ObservableList<User> usersList = FXCollections.observableArrayList();
    private final ObservableList<Result> detectionsList = FXCollections.observableArrayList();
    private final ObservableList<Result> detectionsFiltered = FXCollections.observableArrayList();
    private final ObservableList<AlertRecord> alertsList = FXCollections.observableArrayList();
    private final ObservableList<MaintenanceRecord> maintenanceList = FXCollections.observableArrayList();
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML
    public void initialize() {
        setupUsers();
        setupDetections();
        setupAlerts();
        setupMaintenance();
        loadData();
    }

    private void setupUsers() {
        userIdCol.setCellValueFactory(c -> new javafx.beans.property.SimpleIntegerProperty(c.getValue().getId()).asObject());
        userNameCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getUsername()));
        userRoleCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getRole()));
        userCreatedCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getCreatedAt()!=null?c.getValue().getCreatedAt().format(FMT):"—"));
        userLastLoginCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getLastLogin()!=null?c.getValue().getLastLogin().format(FMT):"Never"));
        newRole.setItems(FXCollections.observableArrayList("viewer", "technician", "user", "admin"));
        newRole.setValue("viewer");
        usersTable.setItems(usersList);
    }

    private void setupDetections() {
        detPanelCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getPanelId()));
        detFileCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getFilename()));
        detSevCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getSeverity()));
        detFaultCol.setCellValueFactory(c -> new javafx.beans.property.SimpleIntegerProperty(c.getValue().getFaultCount()).asObject());
        detPrimaryCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getPrimaryFaultType()));
        detTimeCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getTime()!=null?c.getValue().getTime().format(FMT):"—"));
        detSevCol.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String sev, boolean empty) {
                super.updateItem(sev, empty);
                if (empty || sev == null) { setText(null); setStyle(""); return; }
                setText(sev);
                String color = switch (sev.toUpperCase()) { case "CRITICAL" -> "#f85149"; case "WARNING" -> "#f0883e"; default -> "#3fb950"; };
                setStyle("-fx-text-fill:" + color + "; -fx-font-weight:bold; -fx-font-family:'Consolas';");
            }
        });
        detSeverityFilter.setItems(FXCollections.observableArrayList("ALL", "CRITICAL", "WARNING", "NORMAL"));
        detSeverityFilter.setValue("ALL");
        detSearchField.textProperty().addListener((o,a,b) -> applyDetectionFilters());
        detSeverityFilter.valueProperty().addListener((o,a,b) -> applyDetectionFilters());
        detectionsTable.setItems(detectionsFiltered);
    }

    private void setupAlerts() {
        alertPanelCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getPanelId()));
        alertSeverityCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getSeverity()));
        alertMessageCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getMessage()));
        alertResolvedCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().isResolved()?"Resolved":"Open"));
        alertTimeCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getCreatedAt()!=null?c.getValue().getCreatedAt().format(FMT):"—"));
        alertsTable.setItems(alertsList);
    }

    private void setupMaintenance() {
        maintPanelCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getPanelId()));
        maintPriorityCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getPriority()));
        maintStatusCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getRepairStatus()));
        maintActionCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getActionTaken()));
        maintTechCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getTechnician()));
        maintTimeCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getCreatedAt()!=null?c.getValue().getCreatedAt().format(FMT):"—"));
        maintenanceStatusBox.setItems(FXCollections.observableArrayList("PENDING", "IN_PROGRESS", "RESOLVED", "REJECTED"));
        maintenanceStatusBox.setValue("IN_PROGRESS");
        maintenanceTable.setItems(maintenanceList);
    }

    private void loadData() {
        usersList.setAll(UserDAO.getAllUsers());
        List<Result> dets = DetectionDAO.getAllDetections();
        detectionsList.setAll(dets);
        applyDetectionFilters();
        alertsList.setAll(AlertDAO.getAllAlerts());
        maintenanceList.setAll(MaintenanceDAO.getAllMaintenance());
        updateAdminAnalytics();
    }

    private void applyDetectionFilters() {
        String q = detSearchField == null ? "" : detSearchField.getText().trim().toLowerCase();
        String sev = detSeverityFilter == null || detSeverityFilter.getValue() == null ? "ALL" : detSeverityFilter.getValue();
        detectionsFiltered.setAll(detectionsList.stream().filter(r -> {
            boolean severityOk = "ALL".equalsIgnoreCase(sev) || r.getSeverity().equalsIgnoreCase(sev);
            boolean searchOk = q.isEmpty() || r.getPanelId().toLowerCase().contains(q) || r.getFilename().toLowerCase().contains(q) || r.getPrimaryFaultType().toLowerCase().contains(q);
            return severityOk && searchOk;
        }).toList());
    }

    private void updateAdminAnalytics() {
        long critical = detectionsList.stream().filter(r -> "CRITICAL".equalsIgnoreCase(r.getSeverity())).count();
        long warning = detectionsList.stream().filter(r -> "WARNING".equalsIgnoreCase(r.getSeverity())).count();
        long normal = detectionsList.stream().filter(r -> "NORMAL".equalsIgnoreCase(r.getSeverity())).count();
        long openAlerts = alertsList.stream().filter(a -> !a.isResolved()).count();
        long pendingMaintenance = maintenanceList.stream().filter(m -> !"RESOLVED".equalsIgnoreCase(m.getRepairStatus())).count();
        String topPanel = detectionsList.stream().collect(java.util.stream.Collectors.groupingBy(Result::getPanelId, java.util.stream.Collectors.counting()))
                .entrySet().stream().max(java.util.Map.Entry.comparingByValue()).map(e -> e.getKey() + " (" + e.getValue() + ")").orElse("None");
        adminAnalyticsLabel.setText("Total: " + detectionsList.size() + " | Critical: " + critical + " | Warning: " + warning + " | Normal: " + normal +
                " | Open alerts: " + openAlerts + " | Pending maintenance: " + pendingMaintenance + " | Most faulty panel: " + topPanel);
    }

    @FXML private void handleAddUser() {
        String u = newUsername.getText().trim();
        String p = newPassword.getText();
        String r = newRole.getValue();
        userMsg.setText("");
        if (u.isEmpty() || p.isEmpty()) { userMsg.setText("Username and password required."); return; }
        if (u.length() < 3) { userMsg.setText("Username min 3 chars."); return; }
        if (p.length() < 6) { userMsg.setText("Password min 6 chars."); return; }
        if (UserDAO.usernameExists(u)) { userMsg.setText("Username already taken."); return; }
        if (UserDAO.register(u, p, r)) {
            userMsg.setStyle("-fx-text-fill:#3fb950; -fx-font-size:11; -fx-font-family:'Consolas';");
            userMsg.setText("User added: " + u);
            newUsername.clear(); newPassword.clear(); loadData();
        } else {
            userMsg.setStyle("-fx-text-fill:#f85149; -fx-font-size:11; -fx-font-family:'Consolas';");
            userMsg.setText("Failed to add user.");
        }
    }

    @FXML private void handleDeleteUser() {
        User sel = usersTable.getSelectionModel().getSelectedItem();
        if (sel == null) { alert("Select a user first."); return; }
        if (Main.getCurrentUser() != null && sel.getId() == Main.getCurrentUser().getId()) { alert("Cannot delete yourself."); return; }
        if (confirm("Delete user '" + sel.getUsername() + "'?")) { UserDAO.deleteUser(sel.getId()); loadData(); }
    }

    @FXML private void handleDeleteDetection() {
        Result sel = detectionsTable.getSelectionModel().getSelectedItem();
        if (sel == null) { alert("Select a detection first."); return; }
        if (confirm("Delete selected detection for panel " + sel.getPanelId() + "?")) {
            if (DetectionDAO.deleteDetection(sel.getId())) { loadData(); alert("Detection deleted."); }
            else alert("Delete failed. Check database connection.");
        }
    }

    @FXML private void handleResolveAlert() {
        AlertRecord sel = alertsTable.getSelectionModel().getSelectedItem();
        if (sel == null) { alert("Select an alert first."); return; }
        AlertDAO.markResolved(sel.getId(), true); loadData();
    }

    @FXML private void handleUpdateMaintenanceStatus() {
        MaintenanceRecord sel = maintenanceTable.getSelectionModel().getSelectedItem();
        if (sel == null) { alert("Select a maintenance record first."); return; }
        String status = maintenanceStatusBox.getValue();
        String tech = technicianField.getText();
        if (MaintenanceDAO.updateStatus(sel.getId(), status, tech)) { loadData(); alert("Maintenance status updated."); }
        else alert("Update failed. Check database connection.");
    }

    @FXML private void handleRefresh() { loadData(); }

    @FXML private void handleExportAll() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Export All Detections");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
        File file = fc.showSaveDialog(detectionsTable.getScene().getWindow());
        if (file == null) return;
        try (FileWriter fw = new FileWriter(file)) {
            fw.write("Panel,Filename,Severity,FaultCount,PrimaryFault,Location,Risk,Priority,MaxTemp,AvgTemp,Confidence,Time\n");
            for (Result r : detectionsFiltered) {
                fw.write(String.format("%s,%s,%s,%d,%s,%s,%.3f,%s,%.1f,%.1f,%.3f,%s\n",
                        csv(r.getPanelId()), csv(r.getFilename()), csv(r.getSeverity()), r.getFaultCount(), csv(r.getPrimaryFaultType()), csv(r.getLocationSummary()), r.getRiskScore(), csv(r.getMaintenancePriority()), r.getMaxTemperature(), r.getAvgTemperature(), r.getAnomalyScore(), r.getTime()!=null?r.getTime().format(FMT):""));
            }
            alert("Exported " + detectionsFiltered.size() + " records to:\n" + file.getAbsolutePath());
        } catch (IOException e) { alert("Export failed: " + e.getMessage()); }
    }

    @FXML private void handleClose() { ((Stage) usersTable.getScene().getWindow()).close(); }

    private String csv(String s) { return s == null ? "" : '"' + s.replace("\"", "\"\"") + '"'; }
    private void alert(String msg) { Alert a = new Alert(Alert.AlertType.INFORMATION); a.setHeaderText(null); a.setContentText(msg); a.showAndWait(); }
    private boolean confirm(String msg) { Alert a = new Alert(Alert.AlertType.CONFIRMATION); a.setHeaderText(null); a.setContentText(msg); return a.showAndWait().filter(b -> b == ButtonType.OK).isPresent(); }
}
