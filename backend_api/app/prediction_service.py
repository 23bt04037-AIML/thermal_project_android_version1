import sys
import shutil
import importlib
import traceback
from pathlib import Path
from typing import Any
from fastapi import UploadFile, HTTPException
from .config import UPLOAD_DIR, GENERATED_DIR, PREDICT_SCRIPT, YOLO_MODEL, ANNOTATIONS_CSV, SKLEARN_MODEL

# Ensure parent directory (where predict.py resides) is in sys.path
if str(PREDICT_SCRIPT.parent) not in sys.path:
    sys.path.insert(0, str(PREDICT_SCRIPT.parent))

try:
    import predict
except Exception as _e:
    predict = None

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
    global predict
    try:
        if predict is not None:
            importlib.reload(predict)
        else:
            import predict
    except Exception as e:
        print(f"[predict_service] Reload error: {e}", file=sys.stderr)

    if predict is not None and hasattr(predict, "process_thermal_image"):
        try:
            res = predict.process_thermal_image(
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
            err_msg = f"Prediction error: {e}\n{traceback.format_exc()}"
            print(f"[predict_service] {err_msg}", file=sys.stderr)
            raise HTTPException(status_code=500, detail=str(e))

    raise HTTPException(status_code=500, detail="predict module is not available")
