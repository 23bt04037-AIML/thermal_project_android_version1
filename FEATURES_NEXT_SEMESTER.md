# Features Added for Next Semester

## 1. YOLO Deep Learning Object Detection
- `predict.py` checks `models/yolo_thermal_best.pt` first.
- If YOLO model exists, prediction uses bounding-box object detection.
- If YOLO model is missing, fallback still works using annotation CSV, sklearn model or threshold heatmap.

## 2. Single Image + Batch Image Processing
- Dashboard supports normal upload and batch upload.
- Batch upload processes multiple thermal images and saves all results in history.

## 3. Fault Type, Severity, Confidence and Location
- Output includes severity, primary fault, detected class summary, confidence, risk and location summary.
- Location summary explains the bounding-box area such as top-left, middle-center, bottom-right.

## 4. Advanced Dashboard Analytics
- Top KPI cards.
- Detection history search and severity filter.
- Analytics panel with most common fault, most faulty panel, average risk and maintenance count.

## 5. PDF Report With Image, Heatmap and Fault Summary
- PDF report generation added using Apache PDFBox.
- Includes original image, heatmap, detected output, latest fault summary, analytics and recent history.

## 6. Admin Panel Upgrade
- User management.
- Detection search/filter/export/delete.
- Analytics summary.
- Alerts and maintenance tabs.

## 7. Dataset Upgrade
- YOLO-format augmented dataset included.
- Additional script added to create a larger augmented dataset.

## 8. Email/SMS-Style Alert Module
- Critical/warning detections generate alert text.
- Alerts are stored in MySQL and visible in Admin Panel.
- Alerts can be marked resolved.

## 9. Maintenance Log and Repair Status
- Fault detections generate maintenance records.
- Admin can update repair status: Pending, In Progress, Resolved, Rejected.
- Technician name can be added.

## 10. Desktop + Optional Web Dashboard
- JavaFX desktop app is upgraded.
- `web_dashboard_next_sem.html` is added as optional front-end concept/demo.

## 11. Predictive Maintenance System
- Risk score calculation.
- Maintenance priority.
- Recommended action.
- Repair status tracking.
