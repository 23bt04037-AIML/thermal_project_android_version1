import json
import shutil
import subprocess
import sys
from pathlib import Path
from typing import Any
from fastapi import UploadFile, HTTPException
from .config import UPLOAD_DIR, GENERATED_DIR, PREDICT_SCRIPT, YOLO_MODEL, ANNOTATIONS_CSV, SKLEARN_MODEL

ALLOWED_EXT = {".jpg", ".jpeg", ".png", ".bmp", ".webp"}

async def save_upload(file: UploadFile, panel_id: str) -> Path:
    ext = Path(file.filename or "image.jpg").suffix.lower()
    if ext not in ALLOWED_EXT:
        raise HTTPException(status_code=400, detail="Only image files are allowed")
    safe_panel = "".join(c for c in panel_id if c.isalnum() or c in "-_")[:50] or "PANEL"
    out = UPLOAD_DIR / f"{safe_panel}_{Path(file.filename or 'thermal.jpg').name}"
    with out.open("wb") as f:
        shutil.copyfileobj(file.file, f)
    return out

def run_prediction(image_path: Path, panel_id: str) -> dict[str, Any]:
    if not PREDICT_SCRIPT.exists():
        raise HTTPException(status_code=500, detail=f"predict.py not found at {PREDICT_SCRIPT}")
    cmd = [
        sys.executable, str(PREDICT_SCRIPT),
        "--image", str(image_path),
        "--panel", panel_id,
        "--output-dir", str(GENERATED_DIR),
        "--yolo-model", str(YOLO_MODEL),
        "--annotations", str(ANNOTATIONS_CSV),
        "--model", str(SKLEARN_MODEL),
    ]
    proc = subprocess.run(cmd, cwd=str(PREDICT_SCRIPT.parent), capture_output=True, text=True, timeout=300)
    output = (proc.stdout or "").strip().splitlines()[-1] if proc.stdout else ""
    if proc.returncode != 0 and not output:
        raise HTTPException(status_code=500, detail=proc.stderr or "Prediction failed")
    try:
        data = json.loads(output)
    except Exception:
        raise HTTPException(status_code=500, detail=f"Invalid prediction output: {output}\n{proc.stderr}")
    if "error" in data:
        raise HTTPException(status_code=500, detail=str(data["error"]))
    return data
