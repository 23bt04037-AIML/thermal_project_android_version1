# FastAPI Backend for Flutter Mobile App

This backend connects the Flutter mobile app with the existing thermal project.

## Run Backend

```bash
cd backend_api
python -m venv venv
venv\Scripts\activate      # Windows
pip install -r requirements.txt
copy .env.example .env
python run_api.py
```

Open API docs:

```text
http://localhost:8000/docs
```

## For Mobile Testing

Use your computer IP address in Flutter:

```text
http://YOUR_LAPTOP_IP:8000
```

For Android emulator only, use:

```text
http://10.0.2.2:8000
```

## Important

Train YOLO first and place the model here:

```text
models/yolo_thermal_best.pt
```

If YOLO model is not available, prediction falls back to annotation CSV / sklearn / threshold detection.
