from pathlib import Path
from datetime import datetime
from reportlab.lib.pagesizes import A4
from reportlab.lib.units import inch
from reportlab.pdfgen import canvas
from .config import REPORT_DIR
from .models import Detection


def create_pdf_report(det: Detection) -> Path:
    out = REPORT_DIR / f"thermal_report_{det.id}.pdf"
    c = canvas.Canvas(str(out), pagesize=A4)
    width, height = A4
    y = height - 0.7 * inch
    c.setFont("Helvetica-Bold", 16)
    c.drawString(0.7 * inch, y, "Thermal Panel Fault Detection Report")
    y -= 0.4 * inch
    c.setFont("Helvetica", 10)
    c.drawString(0.7 * inch, y, f"Generated: {datetime.now().strftime('%Y-%m-%d %H:%M:%S')}")
    y -= 0.35 * inch
    fields = [
        ("Panel ID", det.panel_id),
        ("Status", det.status),
        ("Severity", det.severity),
        ("Primary Fault", det.primary_fault),
        ("Classes", det.detected_classes or "None"),
        ("Fault Count", str(det.fault_count)),
        ("Max Temperature", f"{det.max_temperature:.2f}"),
        ("Average Temperature", f"{det.avg_temperature:.2f}"),
        ("Anomaly Score", f"{det.anomaly_score:.3f}"),
        ("Risk Score", f"{det.risk_score:.3f}"),
        ("Maintenance Priority", det.maintenance_priority or "LOW"),
        ("Repair Status", det.repair_status or "PENDING"),
    ]
    c.setFont("Helvetica-Bold", 11)
    c.drawString(0.7 * inch, y, "Fault Summary")
    y -= 0.25 * inch
    c.setFont("Helvetica", 10)
    for k, v in fields:
        c.drawString(0.8 * inch, y, f"{k}: {v}")
        y -= 0.22 * inch
    y -= 0.1 * inch
    c.setFont("Helvetica-Bold", 11)
    c.drawString(0.7 * inch, y, "Location")
    y -= 0.22 * inch
    text = c.beginText(0.8 * inch, y)
    text.setFont("Helvetica", 9)
    for line in (det.location_summary or "No location available.").split("; "):
        text.textLine(line[:110])
    c.drawText(text)
    y -= 0.8 * inch
    c.setFont("Helvetica-Bold", 11)
    c.drawString(0.7 * inch, y, "Recommendation")
    y -= 0.22 * inch
    text = c.beginText(0.8 * inch, y)
    text.setFont("Helvetica", 9)
    rec = det.recommendation or "No recommendation available."
    for i in range(0, len(rec), 105):
        text.textLine(rec[i:i+105])
    c.drawText(text)
    y -= 1.0 * inch
    for label, p in [("Detected Image", det.annotated_image_path), ("Heatmap Image", det.heatmap_image_path)]:
        if p and Path(p).exists():
            if y < 2.4 * inch:
                c.showPage()
                y = height - 0.7 * inch
            c.setFont("Helvetica-Bold", 11)
            c.drawString(0.7 * inch, y, label)
            y -= 0.15 * inch
            try:
                c.drawImage(str(p), 0.7 * inch, y - 2.2 * inch, width=3.2 * inch, height=2.2 * inch, preserveAspectRatio=True, mask='auto')
                y -= 2.55 * inch
            except Exception:
                c.setFont("Helvetica", 9)
                c.drawString(0.8 * inch, y, f"Image could not be embedded: {p}")
                y -= 0.3 * inch
    c.save()
    return out
