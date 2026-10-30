# Thermal Monitor Mobile App - Flutter

This is the Flutter mobile application for the next-semester upgraded thermal panel fault detection project.

## Features Included

- Login/Register
- Mobile dashboard analytics
- Camera capture
- Gallery image upload
- AI thermal fault prediction through FastAPI
- Detection result screen with severity, confidence, risk score and recommendation
- Detected image + heatmap view
- Detection history
- Critical alert list and resolve alert
- Maintenance / repair status update
- PDF report download and open
- Role-ready mobile workflow for Admin / Technician / Viewer

## Run Flutter App

Install Flutter SDK and Android Studio, then run:

```bash
cd mobile_app/thermal_monitor_mobile
flutter pub get
flutter run
```

## Backend URL

Default API URL is:

```text
http://10.0.2.2:8000
```

This works for Android Emulator.

For real mobile phone, run FastAPI backend on laptop and change API URL to your laptop IP:

```bash
flutter run --dart-define=API_BASE_URL=http://192.168.1.10:8000
```

Or edit:

```text
lib/config/app_config.dart
```

## Build APK

```bash
flutter build apk --release
```

APK output:

```text
build/app/outputs/flutter-apk/app-release.apk
```

## Required Android Permissions

The app uses `image_picker`, so Android camera/gallery permissions are handled by the plugin. If Android Studio asks for platform folders, run:

```bash
flutter create . --platforms=android,web
flutter pub get
```

This keeps the existing `lib/` source code and generates Android/Web runner files.
