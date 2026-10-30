# Next Semester Upgrade - AI Thermal Fault Detection and Predictive Maintenance

This upgraded project converts the previous semester JavaFX thermal anomaly project into a more complete **AI-based electrical panel fault detection and predictive maintenance system**.

## New Features Added

| Feature | Status in this ZIP |
|---|---|
| YOLO deep learning object detection | Added through `predict.py`, YOLO dataset, and Kaggle training script. Put trained model at `models/yolo_thermal_best.pt`. |
| Image upload + batch image processing | Added in JavaFX dashboard with `Batch Upload`. |
| Fault type, severity, confidence, location | Added in Python output, Java result model, dashboard, CSV and reports. |
| Advanced dashboard with analytics | Added dashboard analytics panel, top cards, filters, and risk summary. |
| PDF report with image, heatmap, fault summary | Added PDF export using Apache PDFBox. |
| Admin panel with delete, filter, search, analytics | Added Admin tabs, search/filter, delete detection, export and analytics. |
| Augmented + larger dataset | Existing YOLO augmented dataset included + large dataset generator script added. |
| Email/SMS-style alert module | Added local alert module and admin alert table. It generates alert text ready for email/SMS integration. |
| Maintenance log and repair status | Added maintenance table, priority, repair status update and technician assignment. |
| Desktop + optional web dashboard | JavaFX desktop upgraded; optional web dashboard files included. |
| Predictive maintenance system | Added risk score, maintenance priority and recommended action. |

## Important Model Note

The ZIP includes the YOLO dataset and code, but a trained YOLO weight file is not bundled unless you train it. Train on Kaggle/Colab and copy:

```text
runs/detect/thermal_fault_yolov8/weights/best.pt
```

to:

```text
models/yolo_thermal_best.pt
```

After that, prediction will use YOLO first. If the YOLO file is missing, the system safely falls back to annotation CSV, sklearn model, and threshold-based heatmap detection.

## Database Setup

For a fresh setup:

```bash
mysql -u root -p < thermal_detection.sql
```

If you already used the old database, either recreate the database or run:

```bash
mysql -u root -p < database_migration_next_sem.sql
```

## Run the JavaFX App

```bash
mvn clean javafx:run
```

Default database:

```text
Database: thermal_db
User: root
Password: blank
```

Change DB details in `DatabaseManager.java` or pass VM properties:

```bash
-Ddb.url=jdbc:mysql://localhost:3306/thermal_db -Ddb.user=root -Ddb.password=yourpassword
```

## Train YOLO on Kaggle

Use:

```text
KAGGLE_YOLO_TRAINING_NEXT_SEM.ipynb.py
```

or the earlier notebook cells provided in ChatGPT. The dataset is available at:

```text
datasets/thermal_yolo_augmented/data.yaml
```

For more images, run:

```bash
python dataset_tools/make_large_augmented_dataset.py --input datasets/thermal_yolo_augmented --output datasets/thermal_yolo_large_augmented --copies 3
```

## Good Explanation for Viva

Previous semester version mainly performed thermal image analysis and annotation-assisted detection. The next semester upgrade uses YOLO object detection and predictive maintenance. It can process single or multiple thermal images, identify fault type and location, calculate severity and risk score, generate alerts, create maintenance tasks, export PDF reports and provide admin analytics.
