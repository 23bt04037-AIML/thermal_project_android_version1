from datetime import datetime
from typing import Optional, Any
from pydantic import BaseModel

class RegisterRequest(BaseModel):
    username: str
    password: str
    role: str = "technician"

class LoginRequest(BaseModel):
    username: str
    password: str

class TokenResponse(BaseModel):
    access_token: str
    token_type: str = "bearer"
    username: str
    role: str

class DetectionOut(BaseModel):
    id: int
    panel_id: str
    filename: str
    status: str
    severity: str
    fault_count: int
    primary_fault: str
    detected_classes: Optional[str] = None
    location_summary: Optional[str] = None
    max_temperature: float = 0.0
    avg_temperature: float = 0.0
    anomaly_score: float = 0.0
    risk_score: float = 0.0
    prediction_source: Optional[str] = None
    maintenance_priority: Optional[str] = None
    recommendation: Optional[str] = None
    repair_status: Optional[str] = None
    annotated_image_url: Optional[str] = None
    heatmap_image_url: Optional[str] = None
    detection_time: Optional[datetime] = None

    class Config:
        from_attributes = True

class MaintenanceUpdate(BaseModel):
    detection_id: Optional[int] = None
    panel_id: str
    priority: str = "LOW"
    repair_status: str = "PENDING"
    action_taken: str
    technician: str = "Unassigned"

class AlertOut(BaseModel):
    id: int
    detection_id: Optional[int] = None
    panel_id: str
    severity: str
    message: str
    resolved: bool
    created_at: Optional[datetime] = None
    class Config:
        from_attributes = True

class DashboardStats(BaseModel):
    total_detections: int
    critical_faults: int
    warning_faults: int
    normal_panels: int
    pending_repairs: int
    resolved_repairs: int
    open_alerts: int
    severity_distribution: dict[str, int]
    fault_distribution: dict[str, int]
