# Next Semester Upgrade: Flutter Mobile Application Development

This version upgrades the thermal electrical panel fault detection system into a multi-platform project:

```text
JavaFX Desktop App + FastAPI Backend + Flutter Mobile App + Web Dashboard + MySQL + YOLO AI Model
```

## What is Added in This Version

| Module | Status |
|---|---|
| Flutter mobile app | Added |
| FastAPI backend for mobile | Added |
| Mobile login/register | Added |
| Mobile dashboard analytics | Added |
| Mobile camera capture | Added |
| Mobile gallery upload | Added |
| Mobile AI fault prediction | Added |
| Mobile result screen | Added |
| Mobile alert screen | Added |
| Mobile maintenance status update | Added |
| Mobile PDF report download | Added |
| Batch prediction API endpoint | Added |

## Architecture

```text
Flutter Mobile App
        ↓ HTTP API
FastAPI Backend
        ↓ calls predict.py
YOLO / ML Thermal Fault Detection
        ↓ stores result
MySQL thermal_db
        ↓ shared data
JavaFX Desktop App + Web Dashboard
```

## Folder Structure

```text
thermal_project/
├── src/                              JavaFX desktop app
├── predict.py                         Python AI prediction bridge
├── backend_api/                       FastAPI backend for Flutter
├── mobile_app/thermal_monitor_mobile/ Flutter mobile app source
├── web_dashboard_next_sem.html        Optional web dashboard
├── thermal_detection.sql              Database schema
├── database_migration_next_sem.sql    Upgrade old DB
└── models/yolo_thermal_best.pt        YOLO model after training
```

## How to Run Complete System

### 1. Setup Database

```bash
mysql -u root -p < thermal_detection.sql
```

### 2. Start FastAPI Backend

```bash
cd backend_api
python -m venv venv
venv\Scripts\activate
pip install -r requirements.txt
copy .env.example .env
python run_api.py
```

Backend URL:

```text
http://localhost:8000
```

API documentation:

```text
http://localhost:8000/docs
```

### 3. Run Flutter App

```bash
cd mobile_app/thermal_monitor_mobile
flutter pub get
flutter run
```

For Android emulator, default API URL is already:

```text
http://10.0.2.2:8000
```

For real mobile phone, use laptop IP:

```bash
flutter run --dart-define=API_BASE_URL=http://192.168.1.10:8000
```

### 4. Build APK

```bash
flutter build apk --release
```

APK path:

```text
mobile_app/thermal_monitor_mobile/build/app/outputs/flutter-apk/app-release.apk
```

## Important Note About YOLO Model

The Flutter app sends the image to FastAPI. FastAPI calls `predict.py`. If YOLO model is available, it uses:

```text
models/yolo_thermal_best.pt
```

If the model is not available, it still works using annotation CSV / sklearn / threshold fallback.

## Best Explanation for Viva

In the upgraded project, a Flutter mobile application is added for field technicians. The technician can capture or upload thermal panel images directly from the mobile device. The mobile app sends the image to a FastAPI backend, where the YOLO-based detection model analyzes the thermal image and returns fault type, severity, confidence score, fault location, heatmap output, risk level, and maintenance recommendation. The result is stored in MySQL and can be viewed from the desktop app, web dashboard, and mobile app. The mobile module also supports alerts, detection history, maintenance status updates, and PDF report viewing.
