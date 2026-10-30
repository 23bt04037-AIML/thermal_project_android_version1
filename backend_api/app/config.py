import os
from pathlib import Path

try:
    from dotenv import load_dotenv
    load_dotenv()
except Exception:
    pass

BASE_DIR = Path(__file__).resolve().parents[1]
PROJECT_ROOT = Path(os.getenv("PROJECT_ROOT", "..")).resolve()

DATABASE_URL = os.getenv(
    "DATABASE_URL",
    "mysql+pymysql://root:@localhost:3306/thermal_db?charset=utf8mb4",
)
SECRET_KEY = os.getenv("SECRET_KEY", "change-this-secret-key-before-demo")
ALGORITHM = "HS256"
ACCESS_TOKEN_EXPIRE_MINUTES = int(os.getenv("ACCESS_TOKEN_EXPIRE_MINUTES", "1440"))

PREDICT_SCRIPT = Path(os.getenv("PREDICT_SCRIPT", str(PROJECT_ROOT / "predict.py"))).resolve()
YOLO_MODEL = Path(os.getenv("YOLO_MODEL", str(PROJECT_ROOT / "models" / "yolo_thermal_best.pt"))).resolve()
ANNOTATIONS_CSV = Path(os.getenv("ANNOTATIONS_CSV", str(PROJECT_ROOT / "thermal" / "_annotations.csv"))).resolve()
SKLEARN_MODEL = Path(os.getenv("SKLEARN_MODEL", str(PROJECT_ROOT / "thermal_model.pkl"))).resolve()

UPLOAD_DIR = BASE_DIR / "uploads"
REPORT_DIR = BASE_DIR / "reports"
GENERATED_DIR = BASE_DIR / "generated"

for p in [UPLOAD_DIR, REPORT_DIR, GENERATED_DIR]:
    p.mkdir(parents=True, exist_ok=True)
