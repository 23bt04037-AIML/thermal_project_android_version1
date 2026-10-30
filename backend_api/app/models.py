from sqlalchemy import Column, Integer, String, Text, Float, DateTime, Boolean, ForeignKey, func
from .database import Base

class User(Base):
    __tablename__ = "users"
    id = Column(Integer, primary_key=True, index=True)
    username = Column(String(50), unique=True, nullable=False, index=True)
    password_hash = Column(String(128), nullable=False)
    salt = Column(String(64), nullable=False, default="api")
    role = Column(String(30), nullable=False, default="technician")
    created_at = Column(DateTime, server_default=func.now())
    last_login = Column(DateTime, nullable=True)

class Detection(Base):
    __tablename__ = "detections"
    id = Column(Integer, primary_key=True, index=True)
    panel_id = Column(String(50), nullable=False, index=True)
    filename = Column(String(255), nullable=False)
    status = Column(String(20), nullable=False)
    severity = Column(String(20), nullable=False)
    fault_count = Column(Integer, nullable=False, default=0)
    primary_fault = Column(String(100), nullable=False, default="None")
    detected_classes = Column(Text)
    location_summary = Column(Text)
    max_temperature = Column(Float, default=0.0)
    avg_temperature = Column(Float, default=0.0)
    anomaly_score = Column(Float, default=0.0)
    risk_score = Column(Float, default=0.0)
    prediction_source = Column(String(50), default="api")
    maintenance_priority = Column(String(30), default="LOW")
    recommendation = Column(Text)
    repair_status = Column(String(30), default="PENDING")
    annotated_image_path = Column(Text)
    heatmap_image_path = Column(Text)
    detection_time = Column(DateTime, server_default=func.now())
    user_id = Column(Integer, ForeignKey("users.id"), nullable=False)

class Alert(Base):
    __tablename__ = "alerts"
    id = Column(Integer, primary_key=True, index=True)
    detection_id = Column(Integer, nullable=True)
    panel_id = Column(String(50), nullable=False, index=True)
    severity = Column(String(20), nullable=False)
    message = Column(Text, nullable=False)
    resolved = Column(Boolean, nullable=False, default=False)
    created_at = Column(DateTime, server_default=func.now())

class MaintenanceLog(Base):
    __tablename__ = "maintenance_logs"
    id = Column(Integer, primary_key=True, index=True)
    detection_id = Column(Integer, nullable=True)
    panel_id = Column(String(50), nullable=False, index=True)
    priority = Column(String(30), default="LOW")
    repair_status = Column(String(30), default="PENDING")
    action_taken = Column(Text, nullable=False)
    technician = Column(String(100), default="Unassigned")
    created_at = Column(DateTime, server_default=func.now())
    updated_at = Column(DateTime, nullable=True)

class Report(Base):
    __tablename__ = "reports"
    id = Column(Integer, primary_key=True, index=True)
    report_path = Column(Text, nullable=False)
    report_type = Column(String(20), default="PDF")
    generated_by = Column(Integer, nullable=True)
    created_at = Column(DateTime, server_default=func.now())
