# Thermal Project - Updated Version

## Main updates applied

- Fixed Java database default URL from `thermal_detection` to `thermal_db`.
- Added safer MySQL schema with extra future-scope tables: `panels`, `alerts`, `maintenance_logs`, and `audit_logs`.
- Fixed admin detection deletion by connecting the UI button to `DetectionDAO.deleteDetection()`.
- Added database ID support in `Result` so selected detection rows can be deleted correctly.
- Removed the visible default admin/password hint from the login screen.
- Added panel ID validation before image processing.
- Improved OpenCV native loader to search for both 4.7 and 4.12 DLL/SO names.
- Updated `predict.py` with YOLO object-detection support.
- Kept fallback modes: YOLO → annotation CSV → sklearn Random Forest → threshold/heatmap.
- Fixed web `index.html` bounding-box drawing because the CSV stores pixel boxes, not normalized boxes.
- Added YOLO dataset converter and training script.
- Generated an augmented YOLO dataset from your current 85 annotated thermal images.

## Generated dataset

The folder below is included:

```text
datasets/thermal_yolo_augmented/
```

It contains 510 images after augmentation, with YOLO labels and `data.yaml`.

Classes:

```text
breaker
hotspot
hotspot and loose connection
```

## Train YOLO model

```bash
pip install -r requirements.txt
python dataset_tools/train_yolo.py --data datasets/thermal_yolo_augmented/data.yaml --epochs 60
```

Then copy best model:

```bash
copy runs\detect\thermal_fault_yolov8\weights\best.pt models\yolo_thermal_best.pt
```

## Important dataset note

The included large dataset is augmented from your own images. It is useful for project training/demo, but it is not the same as collecting new real thermal panel images. For a stronger final-year project, add real public/field data and retrain YOLO.

---

# Next Semester Upgrade Addendum

The project now includes the next-semester upgrade modules listed in `FEATURES_NEXT_SEMESTER.md` and `NEXT_SEMESTER_UPGRADE_README.md`.

Important new files:

```text
NEXT_SEMESTER_UPGRADE_README.md
FEATURES_NEXT_SEMESTER.md
KAGGLE_YOLO_TRAINING_NEXT_SEM.ipynb.py
database_migration_next_sem.sql
web_dashboard_next_sem.html
dataset_tools/make_large_augmented_dataset.py
```

Use `thermal_detection.sql` for fresh setup. Use `database_migration_next_sem.sql` only when upgrading an old database.
