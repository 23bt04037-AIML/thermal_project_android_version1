import shutil
from pathlib import Path
from datetime import datetime
from fastapi import FastAPI, Depends, UploadFile, File, Form, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from fastapi.staticfiles import StaticFiles
from fastapi.responses import FileResponse
from sqlalchemy import func, desc
from sqlalchemy.orm import Session

from .database import Base, engine, get_db, SessionLocal
from .models import User, Detection, Alert, MaintenanceLog, Report
from .schemas import RegisterRequest, LoginRequest, TokenResponse, MaintenanceUpdate, DashboardStats
from .security import hash_password, verify_password, create_access_token, get_current_user
from .prediction_service import save_upload, run_prediction
from .report_service import create_pdf_report
from .config import GENERATED_DIR, REPORT_DIR, UPLOAD_DIR

app = FastAPI(
    title="Thermal Fault Detection Mobile API",
    description="FastAPI backend for Flutter mobile app + JavaFX project.",
    version="2.0.0-mobile",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

Base.metadata.create_all(bind=engine)

def seed_default_data():
    db = SessionLocal()
    try:
        admin = db.query(User).filter(User.username == "admin").first()
        if not admin:
            pw_hash, salt = hash_password("admin123")
            admin_user = User(
                username="admin",
                password_hash=pw_hash,
                salt=salt,
                role="admin"
            )
            db.add(admin_user)
            db.commit()
            print("[Startup] Created default admin user ('admin' / 'admin123')")
    except Exception as e:
        print(f"[Startup] Error seeding default data: {e}")
    finally:
        db.close()

seed_default_data()

app.mount("/generated", StaticFiles(directory=str(GENERATED_DIR)), name="generated")
app.mount("/uploads", StaticFiles(directory=str(UPLOAD_DIR)), name="uploads")
app.mount("/reports", StaticFiles(directory=str(REPORT_DIR)), name="reports")


def detection_to_dict(det: Detection) -> dict:
    d = {
        "id": det.id,
        "panel_id": det.panel_id,
        "filename": det.filename,
        "status": det.status,
        "severity": det.severity,
        "fault_count": det.fault_count,
        "primary_fault": det.primary_fault,
        "detected_classes": det.detected_classes,
        "location_summary": det.location_summary,
        "max_temperature": det.max_temperature,
        "avg_temperature": det.avg_temperature,
        "anomaly_score": det.anomaly_score,
        "risk_score": det.risk_score,
        "prediction_source": det.prediction_source,
        "maintenance_priority": det.maintenance_priority,
        "recommendation": det.recommendation,
        "repair_status": det.repair_status,
        "detection_time": det.detection_time.isoformat() if det.detection_time else None,
    }
    for key, p in [("annotated_image_url", det.annotated_image_path), ("heatmap_image_url", det.heatmap_image_path)]:
        d[key] = None
        if p:
            path = Path(p)
            if path.exists():
                dest = GENERATED_DIR / path.name
                if not dest.exists():
                    try:
                        shutil.copy(path, dest)
                    except Exception:
                        pass
                d[key] = f"/generated/{path.name}"
    return d

@app.get("/")
def root():
    return {"status": "running", "message": "Thermal mobile API is ready"}

@app.post("/api/register", response_model=TokenResponse)
def register(req: RegisterRequest, db: Session = Depends(get_db)):
    username = req.username.strip()
    if len(username) < 3 or len(req.password) < 4:
        raise HTTPException(400, "Username/password too short")
    if db.query(User).filter(User.username == username).first():
        raise HTTPException(400, "Username already exists")
    pw_hash, salt = hash_password(req.password)
    user = User(username=username, password_hash=pw_hash, salt=salt, role=req.role)
    db.add(user)
    db.commit()
    token = create_access_token({"sub": username, "role": req.role})
    return TokenResponse(access_token=token, username=username, role=req.role)

@app.post("/api/login", response_model=TokenResponse)
def login(req: LoginRequest, db: Session = Depends(get_db)):
    user = db.query(User).filter(User.username == req.username.strip()).first()
    if not user or not verify_password(req.password, user.password_hash, user.salt):
        raise HTTPException(401, "Invalid username or password")
    user.last_login = datetime.now()
    db.commit()
    token = create_access_token({"sub": user.username, "role": user.role})
    return TokenResponse(access_token=token, username=user.username, role=user.role)

@app.post("/api/predict")
async def predict(
    panel_id: str = Form(...),
    image: UploadFile = File(...),
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
):
    image_path = await save_upload(image, panel_id)
    pred = run_prediction(image_path, panel_id)
    det = Detection(
        panel_id=panel_id,
        filename=pred.get("filename", image.filename or image_path.name),
        status=pred.get("status", "UNKNOWN"),
        severity=pred.get("severity", "UNKNOWN"),
        fault_count=int(pred.get("fault_count", 0)),
        primary_fault=pred.get("primary_fault", "None"),
        detected_classes=pred.get("classes", "None"),
        location_summary=pred.get("location_summary"),
        max_temperature=float(pred.get("max_temp", 0.0)),
        avg_temperature=float(pred.get("avg_temp", 0.0)),
        anomaly_score=float(pred.get("anomaly_score", 0.0)),
        risk_score=float(pred.get("risk_score", 0.0)),
        prediction_source=pred.get("source", "api"),
        maintenance_priority=pred.get("maintenance_priority", "LOW"),
        recommendation=pred.get("recommendation"),
        repair_status="PENDING" if pred.get("status") == "FAULT" else "NOT_REQUIRED",
        annotated_image_path=pred.get("annotated_image"),
        heatmap_image_path=pred.get("heatmap_image"),
        user_id=user.id,
    )
    db.add(det)
    db.commit()
    db.refresh(det)
    if det.severity in {"WARNING", "CRITICAL"} or det.status == "FAULT":
        alert = Alert(
            detection_id=det.id,
            panel_id=det.panel_id,
            severity=det.severity,
            message=pred.get("alert_message") or f"{det.severity} fault detected in {det.panel_id}",
        )
        db.add(alert)
        db.commit()
    data = detection_to_dict(det)
    data["boxes"] = pred.get("boxes", [])
    data["alert_message"] = pred.get("alert_message")
    return data

@app.get("/api/history")
def history(limit: int = 50, db: Session = Depends(get_db), user: User = Depends(get_current_user)):
    q = db.query(Detection).order_by(desc(Detection.id)).limit(min(limit, 200)).all()
    return [detection_to_dict(x) for x in q]

@app.get("/api/detections/{detection_id}")
def get_detection(detection_id: int, db: Session = Depends(get_db), user: User = Depends(get_current_user)):
    det = db.query(Detection).filter(Detection.id == detection_id).first()
    if not det:
        raise HTTPException(404, "Detection not found")
    return detection_to_dict(det)

@app.get("/api/alerts")
def alerts(db: Session = Depends(get_db), user: User = Depends(get_current_user)):
    rows = db.query(Alert).order_by(desc(Alert.id)).limit(100).all()
    return [
        {
            "id": a.id,
            "detection_id": a.detection_id,
            "panel_id": a.panel_id,
            "severity": a.severity,
            "message": a.message,
            "resolved": a.resolved,
            "created_at": a.created_at.isoformat() if a.created_at else None,
        }
        for a in rows
    ]

@app.post("/api/alerts/{alert_id}/resolve")
def resolve_alert(alert_id: int, db: Session = Depends(get_db), user: User = Depends(get_current_user)):
    a = db.query(Alert).filter(Alert.id == alert_id).first()
    if not a:
        raise HTTPException(404, "Alert not found")
    a.resolved = True
    db.commit()
    return {"message": "Alert resolved"}

@app.post("/api/maintenance/update")
def update_maintenance(req: MaintenanceUpdate, db: Session = Depends(get_db), user: User = Depends(get_current_user)):
    log = MaintenanceLog(
        detection_id=req.detection_id,
        panel_id=req.panel_id,
        priority=req.priority,
        repair_status=req.repair_status,
        action_taken=req.action_taken,
        technician=req.technician or user.username,
    )
    db.add(log)
    if req.detection_id:
        det = db.query(Detection).filter(Detection.id == req.detection_id).first()
        if det:
            det.repair_status = req.repair_status
    db.commit()
    return {"message": "Maintenance updated", "id": log.id}

@app.get("/api/maintenance")
def maintenance(db: Session = Depends(get_db), user: User = Depends(get_current_user)):
    rows = db.query(MaintenanceLog).order_by(desc(MaintenanceLog.id)).limit(100).all()
    return [
        {
            "id": m.id,
            "detection_id": m.detection_id,
            "panel_id": m.panel_id,
            "priority": m.priority,
            "repair_status": m.repair_status,
            "action_taken": m.action_taken,
            "technician": m.technician,
            "created_at": m.created_at.isoformat() if m.created_at else None,
        }
        for m in rows
    ]

@app.get("/api/dashboard/stats", response_model=DashboardStats)
def dashboard_stats(db: Session = Depends(get_db), user: User = Depends(get_current_user)):
    total = db.query(func.count(Detection.id)).scalar() or 0
    critical = db.query(func.count(Detection.id)).filter(Detection.severity == "CRITICAL").scalar() or 0
    warning = db.query(func.count(Detection.id)).filter(Detection.severity == "WARNING").scalar() or 0
    normal = db.query(func.count(Detection.id)).filter(Detection.status == "NORMAL").scalar() or 0
    pending = db.query(func.count(Detection.id)).filter(Detection.repair_status.in_(["PENDING", "IN_PROGRESS"])).scalar() or 0
    resolved = db.query(func.count(Detection.id)).filter(Detection.repair_status == "RESOLVED").scalar() or 0
    open_alerts = db.query(func.count(Alert.id)).filter(Alert.resolved == False).scalar() or 0
    sev_rows = db.query(Detection.severity, func.count(Detection.id)).group_by(Detection.severity).all()
    fault_rows = db.query(Detection.primary_fault, func.count(Detection.id)).group_by(Detection.primary_fault).all()
    return DashboardStats(
        total_detections=total,
        critical_faults=critical,
        warning_faults=warning,
        normal_panels=normal,
        pending_repairs=pending,
        resolved_repairs=resolved,
        open_alerts=open_alerts,
        severity_distribution={str(k): int(v) for k, v in sev_rows},
        fault_distribution={str(k): int(v) for k, v in fault_rows},
    )

@app.get("/api/report/{detection_id}")
def report(detection_id: int, db: Session = Depends(get_db), user: User = Depends(get_current_user)):
    det = db.query(Detection).filter(Detection.id == detection_id).first()
    if not det:
        raise HTTPException(404, "Detection not found")
    pdf = create_pdf_report(det)
    db.add(Report(report_path=str(pdf), report_type="PDF", generated_by=user.id))
    db.commit()
    return FileResponse(str(pdf), media_type="application/pdf", filename=pdf.name)

@app.post("/api/predict-batch")
async def predict_batch(
    panel_id: str = Form(...),
    images: list[UploadFile] = File(...),
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
):
    """Batch image processing endpoint for future mobile/web use."""
    results = []
    for image in images:
        image_path = await save_upload(image, panel_id)
        pred = run_prediction(image_path, panel_id)
        det = Detection(
            panel_id=panel_id,
            filename=pred.get("filename", image.filename or image_path.name),
            status=pred.get("status", "UNKNOWN"),
            severity=pred.get("severity", "UNKNOWN"),
            fault_count=int(pred.get("fault_count", 0)),
            primary_fault=pred.get("primary_fault", "None"),
            detected_classes=pred.get("classes", "None"),
            location_summary=pred.get("location_summary"),
            max_temperature=float(pred.get("max_temp", 0.0)),
            avg_temperature=float(pred.get("avg_temp", 0.0)),
            anomaly_score=float(pred.get("anomaly_score", 0.0)),
            risk_score=float(pred.get("risk_score", 0.0)),
            prediction_source=pred.get("source", "api_batch"),
            maintenance_priority=pred.get("maintenance_priority", "LOW"),
            recommendation=pred.get("recommendation"),
            repair_status="PENDING" if pred.get("status") == "FAULT" else "NOT_REQUIRED",
            annotated_image_path=pred.get("annotated_image"),
            heatmap_image_path=pred.get("heatmap_image"),
            user_id=user.id,
        )
        db.add(det)
        db.commit()
        db.refresh(det)
        if det.severity in {"WARNING", "CRITICAL"} or det.status == "FAULT":
            db.add(Alert(
                detection_id=det.id,
                panel_id=det.panel_id,
                severity=det.severity,
                message=pred.get("alert_message") or f"{det.severity} fault detected in {det.panel_id}",
            ))
            db.commit()
        results.append(detection_to_dict(det))
    return {"count": len(results), "results": results}
