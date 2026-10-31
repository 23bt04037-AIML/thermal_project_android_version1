import importlib.util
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

    # 1. Try in-process execution (saves memory & eliminates 502 subprocess overhead on cloud hosts)
    try:
        if str(PREDICT_SCRIPT.parent) not in sys.path:
            sys.path.insert(0, str(PREDICT_SCRIPT.parent))
        spec = importlib.util.spec_from_file_location("predict_mod", str(PREDICT_SCRIPT))
        if spec and spec.loader:
            predict_mod = importlib.util.module_from_spec(spec)
            spec.loader.exec_module(predict_mod)
            if hasattr(predict_mod, "process_thermal_image"):
                res = predict_mod.process_thermal_image(
                    image_path=str(image_path),
                    panel_id=panel_id,
                    annotations_path=str(ANNOTATIONS_CSV),
                    model_path=str(SKLEARN_MODEL),
                    yolo_model_path=str(YOLO_MODEL),
                    output_dir=str(GENERATED_DIR),
                )
                if "error" in res:
                    raise HTTPException(status_code=500, detail=str(res["error"]))
                return res
    except Exception as e:
        if isinstance(e, HTTPException):
            raise e

    # 2. Subprocess fallback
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
