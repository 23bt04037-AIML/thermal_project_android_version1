package com.example.thermal;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

public class DashboardController {

    @FXML private Label  userLabel;
    @FXML private Button adminBtn;
    @FXML private Label  totalLabel;
    @FXML private Label  criticalLabel;
    @FXML private Label  warningLabel;
    @FXML private Label  normalLabel;

    @FXML private TextField panelIdField;
    @FXML private Button uploadButton;
    @FXML private Button batchButton;
    @FXML private Button processButton;
    @FXML private ProgressIndicator loadingSpinner;

    @FXML private ImageView originalImageView;
    @FXML private ImageView resultImageView;
    @FXML private ImageView heatmapImageView;

    @FXML private Label statusLabel;
    @FXML private Label severityLabel;
    @FXML private Label filenameLabel;
    @FXML private Label maxTempLabel;
    @FXML private Label avgTempLabel;
    @FXML private Label hotspotIntensityLabel;
    @FXML private Label thermalGradientLabel;
    @FXML private Label stdTemperatureLabel;
    @FXML private Label riskLabel;
    @FXML private Label locationLabel;
    @FXML private TextArea recommendationArea;
    @FXML private TextArea alertPreviewArea;
    @FXML private TextArea analyticsArea;

    @FXML private TextField historySearchField;
    @FXML private ComboBox<String> severityFilter;

    @FXML private TableView<Result> historyTable;
    @FXML private TableColumn<Result, String> panelIdColumn;
    @FXML private TableColumn<Result, String> filenameColumn;
    @FXML private TableColumn<Result, String> statusColumn;
    @FXML private TableColumn<Result, Double> temperatureColumn;
    @FXML private TableColumn<Result, String> timeColumn;
    @FXML private Label recordCountLabel;

    @FXML private Button clearLogButton;
    @FXML private Button exportButton;
    @FXML private Button reportButton;
    @FXML private Button htmlReportButton;

    private final ObservableList<Result> results = FXCollections.observableArrayList();
    private final ObservableList<Result> filteredResults = FXCollections.observableArrayList();
    private File selectedImageFile;
    private File latestDetectedImage;
    private File latestHeatmapImage;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @FXML
    public void initialize() {
        User user = Main.getCurrentUser();
        if (user != null) {
            userLabel.setText("👤 " + user.getUsername() + "  [" + user.getRole() + "]");
            if (!user.isAdmin()) adminBtn.setVisible(false);
        }

        panelIdColumn.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getPanelId()));
        filenameColumn.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getFilename()));
        statusColumn.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getSeverity()));
        temperatureColumn.setCellValueFactory(c -> new javafx.beans.property.SimpleDoubleProperty(c.getValue().getMaxTemperature()).asObject());
        timeColumn.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getTime() != null ? c.getValue().getTime().format(FMT) : ""));

        statusColumn.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String sev, boolean empty) {
                super.updateItem(sev, empty);
                if (empty || sev == null) { setText(null); setStyle(""); return; }
                setText(sev);
                String color = switch (sev.toUpperCase()) { case "CRITICAL" -> "#f85149"; case "WARNING" -> "#f0883e"; default -> "#3fb950"; };
                setStyle("-fx-text-fill:" + color + "; -fx-font-weight:bold; -fx-font-family:'Consolas';");
            }
        });

        historyTable.setItems(filteredResults);
        results.addListener((javafx.collections.ListChangeListener<Result>) c -> {
            applyHistoryFilters();
            updateSummaryCards();
            updateAnalytics();
        });
        filteredResults.addListener((javafx.collections.ListChangeListener<Result>) c -> recordCountLabel.setText(String.valueOf(filteredResults.size())));

        severityFilter.setItems(FXCollections.observableArrayList("ALL", "CRITICAL", "WARNING", "NORMAL"));
        severityFilter.setValue("ALL");
        severityFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyHistoryFilters());
        historySearchField.textProperty().addListener((obs, oldVal, newVal) -> applyHistoryFilters());

        loadHistoryFromDB();
        applyHistoryFilters();
        updateSummaryCards();
        updateAnalytics();

        panelIdField.setOnAction(e -> { if (!processButton.isDisabled()) handleProcessImage(); });
        panelIdField.textProperty().addListener((obs, oldVal, newVal) -> processButton.setDisable(selectedImageFile == null || newVal.trim().isEmpty()));
    }

    @FXML
    private void handleUploadImage() {
        FileChooser fc = imageChooser("Select Thermal Image");
        selectedImageFile = fc.showOpenDialog(null);
        if (selectedImageFile != null) {
            originalImageView.setImage(new Image(selectedImageFile.toURI().toString()));
            resultImageView.setImage(null);
            heatmapImageView.setImage(null);
            latestDetectedImage = null;
            latestHeatmapImage = null;
            filenameLabel.setText("📂 " + selectedImageFile.getName());
            processButton.setDisable(panelIdField.getText().trim().isEmpty());
        }
    }

    @FXML
    private void handleProcessImage() {
        String panelId = panelIdField.getText().trim();
        if (!validateReady(panelId, selectedImageFile)) return;
        setBusy(true);
        Task<Result> task = new Task<>() {
            @Override protected Result call() { return processSingleFile(selectedImageFile, panelId, true); }
        };
        task.setOnSucceeded(e -> {
            Result result = task.getValue();
            if (result != null) {
                handleCompletedResult(result, true);
            }
            setBusy(false);
        });
        task.setOnFailed(e -> { showAlert("Processing Failed", "Error: " + task.getException().getMessage()); setBusy(false); });
        new Thread(task, "single-image-processing").start();
    }

    @FXML
    private void handleBatchUploadImages() {
        String panelId = panelIdField.getText().trim();
        if (panelId.isEmpty() || !Validator.isValidPanelId(panelId)) {
            showAlert("Invalid Panel ID", Validator.getPanelIdError(panelId));
            return;
        }
        FileChooser fc = imageChooser("Select Multiple Thermal Images");
        List<File> files = fc.showOpenMultipleDialog(null);
        if (files == null || files.isEmpty()) return;

        setBusy(true);
        Task<List<Result>> task = new Task<>() {
            @Override protected List<Result> call() {
                List<Result> batch = new ArrayList<>();
                int i = 0;
                for (File f : files) {
                    updateMessage("Processing " + (++i) + "/" + files.size() + ": " + f.getName());
                    Result r = processSingleFile(f, panelId, false);
                    if (r != null) batch.add(r);
                }
                return batch;
            }
        };
        task.setOnSucceeded(e -> {
            List<Result> batch = task.getValue();
            for (Result r : batch) {
                persistAndAddResult(r);
            }
            if (!batch.isEmpty()) {
                Result last = batch.get(batch.size() - 1);
                selectedImageFile = new File(last.getFilename());
                updateUI(last);
                File ann = new File(last.getAnnotatedImagePath());
                if (ann.exists()) resultImageView.setImage(new Image(ann.toURI().toString()));
                File heat = new File(last.getHeatmapImagePath());
                if (heat.exists()) heatmapImageView.setImage(new Image(heat.toURI().toString()));
            }
            showAlert("Batch Processing Complete", "Processed " + batch.size() + " thermal images. Results were saved in history.");
            setBusy(false);
        });
        task.setOnFailed(e -> { showAlert("Batch Failed", "Error: " + task.getException().getMessage()); setBusy(false); });
        new Thread(task, "batch-image-processing").start();
    }

    private FileChooser imageChooser(String title) {
        FileChooser fc = new FileChooser();
        fc.setTitle(title);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Thermal Images", "*.png", "*.jpg", "*.jpeg", "*.bmp", "*.tiff"));
        return fc;
    }

    private boolean validateReady(String panelId, File imageFile) {
        if (imageFile == null || panelId.isEmpty()) { showAlert("Error", "Please select an image and enter a Panel ID."); return false; }
        if (!Validator.isValidPanelId(panelId)) { showAlert("Invalid Panel ID", Validator.getPanelIdError(panelId)); return false; }
        return true;
    }

    private Result processSingleFile(File imageFile, String panelId, boolean updateImages) {
        try {
            Result result = PythonBridgeService.runPython(imageFile, panelId);
            if (result == null) result = generateMockResult(panelId, imageFile);
            PredictiveMaintenanceService.enrich(result);
            if (updateImages) {
                Platform.runLater(() -> {
                    originalImageView.setImage(new Image(imageFile.toURI().toString()));
                    File ann = new File(result.getAnnotatedImagePath());
                    File heat = new File(result.getHeatmapImagePath());
                    latestDetectedImage = ann.exists() ? ann : null;
                    latestHeatmapImage = heat.exists() ? heat : null;
                    resultImageView.setImage(ann.exists() ? new Image(ann.toURI().toString()) : originalImageView.getImage());
                    heatmapImageView.setImage(heat.exists() ? new Image(heat.toURI().toString()) : null);
                });
            }
            return result;
        } catch (Exception e) {
            System.err.println("Processing error: " + e.getMessage());
            return generateMockResult(panelId, imageFile);
        }
    }

    private void handleCompletedResult(Result result, boolean showPopup) {
        updateUI(result);
        persistAndAddResult(result);
        if (showPopup && !"NORMAL".equalsIgnoreCase(result.getSeverity())) {
            showAlert("⚠ Anomaly Detected", result.getAlertMessage() + "\n\nRecommendation:\n" + result.getRecommendation());
        }
    }

    private void persistAndAddResult(Result result) {
        results.add(0, result);
        User user = Main.getCurrentUser();
        if (user != null) {
            if (DetectionDAO.saveDetection(result, user.getId())) {
                if (!"NORMAL".equalsIgnoreCase(result.getSeverity())) {
                    AlertDAO.createAlertFromResult(result);
                    MaintenanceDAO.createPendingFromResult(result);
                }
            }
        }
    }

    private Result generateMockResult(String panelId, File imageFile) {
        Result r = new Result("NORMAL", 45.0, java.time.LocalDateTime.now(), panelId, 0.1);
        r.setFilename(imageFile != null ? imageFile.getName() : "unknown.jpg");
        r.setSeverity("NORMAL");
        r.setFaultCount(0);
        r.setPrimaryFaultType("None");
        r.setLocationSummary("No fault location detected.");
        PredictiveMaintenanceService.enrich(r);
        return r;
    }

    private void updateUI(Result result) {
        String sev = result.getSeverity().toUpperCase();
        statusLabel.setText("STATUS: " + sev);
        String color = switch (sev) { case "CRITICAL" -> "#f85149"; case "WARNING" -> "#f0883e"; default -> "#3fb950"; };
        statusLabel.setStyle("-fx-text-fill:" + color + "; -fx-font-size:14; -fx-font-weight:bold; -fx-font-family:'Consolas'; -fx-padding:8 16; -fx-background-color:#0d1117; -fx-border-color:" + color + "; -fx-border-width:1; -fx-border-radius:2;");
        severityLabel.setText("Severity: " + sev);
        filenameLabel.setText("📂 " + result.getFilename());
        maxTempLabel.setText("🌡 Max Temp: " + String.format("%.1f°C", result.getMaxTemperature()));
        avgTempLabel.setText("📊 Avg Temp: " + String.format("%.1f°C", result.getAvgTemperature()));
        hotspotIntensityLabel.setText("🚨 Faults: " + result.getFaultCount() + " (" + result.getPrimaryFaultType() + ")");
        thermalGradientLabel.setText("🔎 Classes: " + result.getDetectedClassesSummary());
        stdTemperatureLabel.setText("📈 Confidence: " + String.format("%.1f%%", result.getAnomalyScore() * 100));
        riskLabel.setText("🛠 Risk: " + String.format("%.0f%%", result.getRiskScore() * 100) + " | Priority: " + result.getMaintenancePriority());
        locationLabel.setText("📍 " + result.getLocationSummary());
        recommendationArea.setText(result.getRecommendation());
        alertPreviewArea.setText(result.getAlertMessage());
    }

    private void loadHistoryFromDB() {
        User user = Main.getCurrentUser();
        if (user == null || !DatabaseManager.isAvailable()) return;
        results.setAll(DetectionDAO.getDetectionsByUser(user.getId()));
    }

    private void applyHistoryFilters() {
        String q = historySearchField == null ? "" : historySearchField.getText().trim().toLowerCase();
        String sev = severityFilter == null || severityFilter.getValue() == null ? "ALL" : severityFilter.getValue();
        filteredResults.setAll(results.stream().filter(r -> {
            boolean severityOk = "ALL".equalsIgnoreCase(sev) || r.getSeverity().equalsIgnoreCase(sev);
            boolean searchOk = q.isEmpty()
                    || r.getPanelId().toLowerCase().contains(q)
                    || r.getFilename().toLowerCase().contains(q)
                    || r.getPrimaryFaultType().toLowerCase().contains(q)
                    || r.getDetectedClassesSummary().toLowerCase().contains(q);
            return severityOk && searchOk;
        }).toList());
    }

    private void updateSummaryCards() {
        int[] stats = computeLocalStats(results);
        totalLabel.setText(String.valueOf(stats[0]));
        criticalLabel.setText(String.valueOf(stats[1]));
        warningLabel.setText(String.valueOf(stats[2]));
        normalLabel.setText(String.valueOf(stats[3]));
    }

    private int[] computeLocalStats(List<Result> list) {
        int[] s = {list.size(), 0, 0, 0};
        for (Result r : list) {
            switch (r.getSeverity().toUpperCase()) { case "CRITICAL" -> s[1]++; case "WARNING" -> s[2]++; default -> s[3]++; }
        }
        return s;
    }

    private void updateAnalytics() {
        if (analyticsArea == null) return;
        Map<String, Integer> faultCounts = new HashMap<>();
        Map<String, Integer> panelCounts = new HashMap<>();
        double avgRisk = 0.0;
        for (Result r : results) {
            faultCounts.merge(r.getPrimaryFaultType(), 1, Integer::sum);
            panelCounts.merge(r.getPanelId(), 1, Integer::sum);
            avgRisk += r.getRiskScore();
        }
        if (!results.isEmpty()) avgRisk /= results.size();
        String topFault = faultCounts.entrySet().stream().max(Map.Entry.comparingByValue()).map(e -> e.getKey() + " (" + e.getValue() + ")").orElse("None");
        String topPanel = panelCounts.entrySet().stream().max(Map.Entry.comparingByValue()).map(e -> e.getKey() + " (" + e.getValue() + ")").orElse("None");
        int pending = (int) results.stream().filter(r -> !"NORMAL".equalsIgnoreCase(r.getSeverity())).count();
        analyticsArea.setText("Advanced Analytics\n" +
                "• Most common fault: " + topFault + "\n" +
                "• Most faulty panel: " + topPanel + "\n" +
                "• Average risk score: " + String.format("%.1f%%", avgRisk * 100) + "\n" +
                "• Pending maintenance items: " + pending + "\n" +
                "• Dataset/Model: YOLO object detection + thermal fallback\n" +
                "• Report: PDF/HTML with image, heatmap and fault summary");
    }

    private void setBusy(boolean busy) {
        loadingSpinner.setVisible(busy);
        uploadButton.setDisable(busy);
        batchButton.setDisable(busy);
        processButton.setDisable(busy || selectedImageFile == null || panelIdField.getText().trim().isEmpty());
        panelIdField.setDisable(busy);
    }

    @FXML private void handleClearLog() {
        results.clear();
        updateSummaryCards();
        showAlert("Local View Cleared", "The current view was cleared. Database history is not deleted.");
    }

    @FXML private void handleExportCSV() {
        if (filteredResults.isEmpty()) { showAlert("Export", "No records to export."); return; }
        FileChooser fc = new FileChooser();
        fc.setTitle("Export History");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        File file = fc.showSaveDialog(null);
        if (file == null) return;
        try (FileWriter writer = new FileWriter(file)) {
            writer.write("Panel ID,Filename,Severity,Fault Count,Primary Fault,Location,Risk,Priority,Recommendation,Max Temp (C),Avg Temp (C),Confidence,Timestamp\n");
            for (Result r : filteredResults) {
                writer.write(String.format("%s,%s,%s,%d,%s,%s,%.3f,%s,%s,%.1f,%.1f,%.3f,%s\n",
                        csv(r.getPanelId()), csv(r.getFilename()), csv(r.getSeverity()), r.getFaultCount(), csv(r.getPrimaryFaultType()),
                        csv(r.getLocationSummary()), r.getRiskScore(), csv(r.getMaintenancePriority()), csv(r.getRecommendation()),
                        r.getMaxTemperature(), r.getAvgTemperature(), r.getAnomalyScore(), r.getTime() != null ? r.getTime().format(FMT) : ""));
            }
            showAlert("Export Success", "Exported " + filteredResults.size() + " records to:\n" + file.getAbsolutePath());
        } catch (IOException ex) { showAlert("Export Error", "Failed: " + ex.getMessage()); }
    }

    @FXML private void handleExportReport() { handleExportPdfReport(); }

    @FXML private void handleExportPdfReport() {
        if (results.isEmpty()) { showAlert("Report", "No detections to report."); return; }
        FileChooser fc = new FileChooser();
        fc.setTitle("Save PDF Report");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Reports", "*.pdf"));
        File file = fc.showSaveDialog(null);
        if (file == null) return;
        try {
            File original = selectedImageFile != null ? selectedImageFile : null;
            File detected = latestDetectedImage != null && latestDetectedImage.exists() ? latestDetectedImage : null;
            File heatmap = latestHeatmapImage != null && latestHeatmapImage.exists() ? latestHeatmapImage : null;
            ReportGenerator.generatePDFReport(new ArrayList<>(results), file, original, detected, heatmap);
            showAlert("PDF Report Generated", "PDF report saved to:\n" + file.getAbsolutePath());
        } catch (Exception e) { showAlert("PDF Report Error", "Failed: " + e.getMessage()); }
    }

    @FXML private void handleExportHtmlReport() {
        if (results.isEmpty()) { showAlert("Report", "No detections to report."); return; }
        FileChooser fc = new FileChooser();
        fc.setTitle("Save HTML Report");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("HTML Reports", "*.html"));
        File file = fc.showSaveDialog(null);
        if (file == null) return;
        try {
            ReportGenerator.generateHTMLReport(new ArrayList<>(results), file);
            showAlert("HTML Report Generated", "HTML report saved to:\n" + file.getAbsolutePath());
        } catch (IOException e) { showAlert("Report Error", "Failed: " + e.getMessage()); }
    }

    @FXML private void handleOpenAdmin() {
        if (Main.getCurrentUser() == null || !Main.getCurrentUser().isAdmin()) { showAlert("Access Denied", "Admin privileges required."); return; }
        try { Stage adminStage = new Stage(); Main.showAdmin(adminStage); }
        catch (Exception e) { showAlert("Error", "Could not open admin panel: " + e.getMessage()); }
    }

    @FXML private void handleLogout() {
        Main.setCurrentUser(null);
        try { Stage stage = (Stage) uploadButton.getScene().getWindow(); Main.showLogin(stage); }
        catch (Exception e) { showAlert("Error", "Logout failed: " + e.getMessage()); }
    }

    private String csv(String s) {
        if (s == null) return "";
        return '"' + s.replace("\"", "\"\"") + '"';
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
