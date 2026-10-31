#!/usr/bin/env python3
"""
predict.py - Thermal image anomaly detector
===========================================
JavaFX calls this script through PythonBridgeService.

Detection priority:
1) YOLO object-detection model, when --yolo-model exists and ultralytics is installed.
2) Annotation CSV, when the uploaded filename exists in _annotations.csv.
3) sklearn/joblib image-level model, when --model exists.
4) OpenCV threshold fallback.

This means the project still works if _annotations.csv is removed, but the strongest
fault-location detection needs a trained YOLO .pt model.

Dependencies:
    pip install opencv-python numpy scikit-learn joblib
Optional YOLO support:
    pip install ultralytics
"""

import argparse
import csv
import json
import os
import sys
import traceback
from pathlib import Path
from typing import Dict, List, Optional, Any

import cv2
import numpy as np


def parse_args():
    p = argparse.ArgumentParser(description="Thermal image anomaly detection")
    p.add_argument("--image", required=True, help="Path to thermal image")
    p.add_argument("--panel", default="UNKNOWN", help="Panel ID")
    p.add_argument("--annotations", default="_annotations.csv", help="Optional Roboflow CSV annotations")
    p.add_argument("--model", default="thermal_model.pkl", help="Optional sklearn/joblib image-level model")
    p.add_argument("--yolo-model", default="models/yolo_thermal_best.pt", help="Optional YOLO object detection model")
    p.add_argument("--output-dir", default=None, help="Folder for annotated output image")
    p.add_argument("--conf", type=float, default=0.25, help="YOLO confidence threshold")
    return p.parse_args()


def load_annotations(csv_path: str) -> Dict[str, List[dict]]:
    """Return filename_lower -> normalized annotation boxes."""
    annotations: Dict[str, List[dict]] = {}
    if not csv_path or not os.path.exists(csv_path):
        return annotations
    try:
        with open(csv_path, newline="", encoding="utf-8-sig") as f:
            reader = csv.DictReader(f)
            required = {"filename", "width", "height", "class", "xmin", "ymin", "xmax", "ymax"}
            if not required.issubset(set(reader.fieldnames or [])):
                print(f"[predict] Warning: invalid annotation columns in {csv_path}", file=sys.stderr)
                return annotations
            for row in reader:
                fn = row.get("filename", "").strip().lower()
                if not fn:
                    continue
                w = max(float(row.get("width", 1) or 1), 1.0)
                h = max(float(row.get("height", 1) or 1), 1.0)
                cls = row.get("class", "unknown").strip().strip('"') or "unknown"
                xmin = np.clip(float(row.get("xmin", 0) or 0) / w, 0, 1)
                ymin = np.clip(float(row.get("ymin", 0) or 0) / h, 0, 1)
                xmax = np.clip(float(row.get("xmax", 0) or 0) / w, 0, 1)
                ymax = np.clip(float(row.get("ymax", 0) or 0) / h, 0, 1)
                if xmax <= xmin or ymax <= ymin:
                    continue
                annotations.setdefault(fn, []).append({
                    "class": cls,
                    "xmin": float(xmin), "ymin": float(ymin),
                    "xmax": float(xmax), "ymax": float(ymax),
                    "confidence": 1.0,
                    "source": "annotation_csv",
                })
    except Exception as e:
        print(f"[predict] Warning: could not load annotations: {e}", file=sys.stderr)
    return annotations


def preprocess(img: np.ndarray) -> np.ndarray:
    gray = cv2.cvtColor(img, cv2.COLOR_BGR2GRAY)
    normalized = cv2.normalize(gray, None, 0, 255, cv2.NORM_MINMAX)
    gaussian = cv2.GaussianBlur(normalized, (5, 5), 0)
    filtered = cv2.medianBlur(gaussian, 5)
    return filtered


def extract_features(img: np.ndarray) -> dict:
    filtered = preprocess(img)
    h, w = filtered.shape
    roi = filtered[int(h * 0.3):int(h * 0.7), int(w * 0.3):int(w * 0.7)]
    if roi.size == 0:
        roi = filtered

    max_temp = float(np.max(roi))
    avg_temp = float(np.mean(roi))
    std_temp = float(np.std(roi))

    gx = cv2.Sobel(roi, cv2.CV_64F, 1, 0)
    gy = cv2.Sobel(roi, cv2.CV_64F, 0, 1)
    gradient = float(np.mean(np.sqrt(gx ** 2 + gy ** 2)))

    threshold = np.percentile(roi, 95)
    hot_pixels = roi[roi >= threshold]
    hotspot = float(np.mean(hot_pixels)) if len(hot_pixels) else 0.0
    pixel_var = float(roi.var())

    return {
        "max_temperature": max_temp,
        "avg_temperature": avg_temp,
        "std_temperature": std_temp,
        "thermal_gradient": gradient,
        "hotspot_intensity": hotspot,
        "pixel_variance": pixel_var,
    }


def threshold_detect(features: dict) -> dict:
    mt = features["max_temperature"]
    hs = features["hotspot_intensity"]

    if mt > 200 or hs > 230:
        severity, status = "CRITICAL", "FAULT"
        score = min(1.0, (max(mt, hs) - 150) / 100)
    elif mt > 160 or hs > 190:
        severity, status = "WARNING", "FAULT"
        score = min(0.8, (max(mt, hs) - 120) / 100)
    else:
        severity, status = "NORMAL", "NORMAL"
        score = max(0.0, (max(mt, hs) - 100) / 100)

    return {
        "status": status,
        "severity": severity,
        "fault_count": 1 if status == "FAULT" else 0,
        "primary_fault": "Overheating" if status == "FAULT" else "None",
        "classes": "Overheating" if status == "FAULT" else "None",
        "anomaly_score": round(float(score), 3),
        "source": "threshold",
    }


def detection_from_boxes(boxes: List[dict], source: str) -> dict:
    if not boxes:
        return {
            "status": "NORMAL", "severity": "NORMAL",
            "fault_count": 0, "primary_fault": "None",
            "classes": "None", "anomaly_score": 0.0,
            "source": source,
        }
    class_counts: Dict[str, int] = {}
    for box in boxes:
        cls = box.get("class", "unknown")
        class_counts[cls] = class_counts.get(cls, 0) + 1
    primary = max(class_counts, key=class_counts.get)
    class_text = ", ".join(sorted(class_counts.keys()))
    has_hotspot = any("hotspot" in c.lower() for c in class_counts)
    has_loose = any("loose" in c.lower() for c in class_counts)
    has_breaker = any("breaker" in c.lower() for c in class_counts)
    severity = "CRITICAL" if has_hotspot or has_loose else "WARNING"
    if has_breaker and not has_hotspot:
        severity = "WARNING"
    scores = [float(b.get("confidence", 1.0)) for b in boxes]
    score = max(scores) if scores else 0.0
    return {
        "status": "FAULT",
        "severity": severity,
        "fault_count": len(boxes),
        "primary_fault": primary,
        "classes": class_text,
        "anomaly_score": round(float(score), 3),
        "source": source,
    }


def yolo_detect(model_path: str, image_path: str, conf: float = 0.25) -> Optional[Dict[str, Any]]:
    resolved_path = model_path
    if not os.path.exists(resolved_path):
        curr_dir = os.path.dirname(os.path.abspath(__file__))
        alt1 = os.path.join(curr_dir, model_path)
        alt2 = os.path.join(curr_dir, "..", model_path)
        if os.path.exists(alt1):
            resolved_path = alt1
        elif os.path.exists(alt2):
            resolved_path = alt2

    if not os.path.exists(resolved_path):
        print(f"[predict] YOLO model file not found at {model_path} or {resolved_path}", file=sys.stderr)
        return None

    try:
        from ultralytics import YOLO
        model = YOLO(resolved_path)
        results = model.predict(source=image_path, conf=conf, verbose=False)
        if not results:
            return {"boxes": [], "det": detection_from_boxes([], "yolo")}
        r = results[0]
        h, w = r.orig_shape[:2]
        boxes: List[dict] = []
        names = getattr(model, "names", {}) or getattr(r, "names", {}) or {}
        for b in r.boxes:
            xyxy = b.xyxy[0].detach().cpu().numpy().astype(float)
            c = int(b.cls[0].detach().cpu().item())
            score = float(b.conf[0].detach().cpu().item())
            cls_name = str(names.get(c, c))
            x1, y1, x2, y2 = xyxy
            boxes.append({
                "class": cls_name,
                "xmin": float(np.clip(x1 / w, 0, 1)),
                "ymin": float(np.clip(y1 / h, 0, 1)),
                "xmax": float(np.clip(x2 / w, 0, 1)),
                "ymax": float(np.clip(y2 / h, 0, 1)),
                "confidence": score,
                "source": "yolo",
            })
        return {"boxes": boxes, "det": detection_from_boxes(boxes, "yolo")}
    except Exception as e:
        print(f"[predict] YOLO detection error: {e}", file=sys.stderr)
        return None


def model_detect(model_path: str, features: dict) -> Optional[dict]:
    if not model_path or not os.path.exists(model_path):
        return None
    try:
        import joblib
        bundle = joblib.load(model_path)
        model = bundle.get("model")
        scaler = bundle.get("scaler")
        le = bundle.get("label_encoder")
        feat_names = bundle.get("features", [
            "max_temperature", "avg_temperature", "thermal_gradient",
            "hotspot_intensity", "pixel_variance",
        ])

        X = np.array([[features.get(f, 0.0) for f in feat_names]])
        if scaler:
            X = scaler.transform(X)
        pred = model.predict(X)[0]
        proba = model.predict_proba(X)[0] if hasattr(model, "predict_proba") else [0.5]
        label = le.inverse_transform([pred])[0] if le else str(pred)
        label_norm = str(label).strip().upper()
        conf = float(max(proba))

        if label_norm in {"NORMAL", "OK", "NO_FAULT", "NO FAULT"}:
            status = "NORMAL"
            severity = "NORMAL"
            primary = "None"
            fault_count = 0
        else:
            status = "FAULT"
            severity = "CRITICAL" if "CRITICAL" in label_norm else "WARNING"
            primary = "Model: " + str(label)
            fault_count = 1

        return {
            "status": status,
            "severity": severity,
            "fault_count": fault_count,
            "primary_fault": primary,
            "classes": str(label),
            "anomaly_score": round(conf, 3),
            "source": "sklearn",
        }
    except Exception as e:
        print(f"[predict] Model load/predict failed: {e}", file=sys.stderr)
        return None


def draw_boxes(img: np.ndarray, anns: List[dict]) -> np.ndarray:
    vis = img.copy()
    h, w = vis.shape[:2]
    colors = {
        "hotspot": (0, 0, 255),
        "hotspot and loose connection": (0, 165, 255),
        "loose connection": (0, 165, 255),
        "breaker": (255, 0, 0),
        "overheating": (0, 0, 255),
    }
    for ann in anns:
        cls = ann.get("class", "unknown")
        color = colors.get(cls.lower(), (128, 128, 128))
        x1 = int(float(ann["xmin"]) * w)
        y1 = int(float(ann["ymin"]) * h)
        x2 = int(float(ann["xmax"]) * w)
        y2 = int(float(ann["ymax"]) * h)
        cv2.rectangle(vis, (x1, y1), (x2, y2), color, 3)
        conf = ann.get("confidence")
        label = cls if conf is None or conf >= 0.999 else f"{cls} {conf:.2f}"
        font = cv2.FONT_HERSHEY_SIMPLEX
        (tw, th), _ = cv2.getTextSize(label, font, 0.6, 2)
        ty = max(y1 - 6, th + 4)
        cv2.rectangle(vis, (x1, ty - th - 4), (x1 + tw + 4, ty + 4), (0, 0, 0), -1)
        cv2.putText(vis, label, (x1 + 2, ty), font, 0.6, color, 2)
    return vis


def draw_threshold_box(img: np.ndarray, features: dict) -> np.ndarray:
    vis = make_heatmap(img)
    gray = preprocess(img)
    mask = gray >= np.percentile(gray, 97)
    mask = mask.astype(np.uint8) * 255
    contours, _ = cv2.findContours(mask, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_SIMPLE)
    if contours:
        c = max(contours, key=cv2.contourArea)
        if cv2.contourArea(c) > 20:
            x, y, w, h = cv2.boundingRect(c)
            cv2.rectangle(vis, (x, y), (x + w, y + h), (0, 0, 255), 3)
            cv2.putText(vis, "Hot Region", (x, max(20, y - 8)), cv2.FONT_HERSHEY_SIMPLEX, 0.6, (0, 0, 255), 2)
    return vis



def box_location_summary(boxes: List[dict]) -> str:
    """Convert normalized boxes to a readable location summary for report/dashboard."""
    if not boxes:
        return "No bounding-box fault location available."
    parts = []
    for i, b in enumerate(boxes[:8], start=1):
        cls = b.get("class", "fault")
        cx = (float(b.get("xmin", 0)) + float(b.get("xmax", 0))) / 2.0
        cy = (float(b.get("ymin", 0)) + float(b.get("ymax", 0))) / 2.0
        hzone = "left" if cx < 0.33 else "center" if cx < 0.66 else "right"
        vzone = "top" if cy < 0.33 else "middle" if cy < 0.66 else "bottom"
        conf = float(b.get("confidence", 1.0)) * 100
        parts.append(f"{i}) {cls} at {vzone}-{hzone} area ({conf:.1f}% confidence)")
    return "; ".join(parts)


def predictive_maintenance(det: dict, features: dict, boxes: List[dict]) -> dict:
    """Rule-based predictive-maintenance decision built from detection + thermal features."""
    severity = str(det.get("severity", "NORMAL")).upper()
    primary = str(det.get("primary_fault", "None"))
    max_temp = float(features.get("max_temperature", 0.0))
    score = float(det.get("anomaly_score", 0.0))
    fault_count = int(det.get("fault_count", 0))

    temp_risk = min(1.0, max(0.0, (max_temp - 120.0) / 120.0))
    base = 0.75 if severity == "CRITICAL" else 0.45 if severity == "WARNING" else 0.10
    risk = min(1.0, base * 0.45 + temp_risk * 0.25 + score * 0.20 + min(1.0, fault_count / 3.0) * 0.10)
    if severity == "CRITICAL" or risk >= 0.70:
        priority = "CRITICAL"
    elif severity == "WARNING" or risk >= 0.45:
        priority = "HIGH"
    elif risk >= 0.25:
        priority = "MEDIUM"
    else:
        priority = "LOW"

    lower = primary.lower()
    if severity == "NORMAL":
        rec = "Panel is currently normal. Continue routine inspection and compare with historical scans."
    elif "loose" in lower:
        rec = "Loose connection suspected. Isolate panel, tighten terminal connections, verify torque, and re-scan after repair."
    elif "breaker" in lower:
        rec = "Breaker abnormality suspected. Inspect breaker load, contact resistance, and replace breaker if heating remains."
    elif "hotspot" in lower or "overheat" in lower:
        rec = "Hotspot/overheating detected. Schedule urgent maintenance, inspect load imbalance, insulation, and terminal resistance."
    else:
        rec = "Thermal anomaly detected. Perform manual inspection and verify with another thermal scan before returning to service."

    alert = "No alert generated. Panel is normal."
    if severity != "NORMAL":
        alert = f"{severity} alert for panel {det.get('panel_id', 'UNKNOWN')}: {primary}. Priority {priority}. Risk {risk*100:.0f}%."

    return {
        "risk_score": round(float(risk), 3),
        "maintenance_priority": priority,
        "recommendation": rec,
        "alert_message": alert,
        "location_summary": box_location_summary(boxes),
    }


def make_heatmap(img: np.ndarray) -> np.ndarray:
    gray = cv2.cvtColor(img, cv2.COLOR_BGR2GRAY)
    norm = cv2.normalize(gray, None, 0, 255, cv2.NORM_MINMAX)
    heatmap = cv2.applyColorMap(norm, cv2.COLORMAP_JET)
    return cv2.addWeighted(img, 0.55, heatmap, 0.45, 0)


def process_thermal_image(
    image_path: str,
    panel_id: str = "UNKNOWN",
    annotations_path: str = "_annotations.csv",
    model_path: str = "thermal_model.pkl",
    yolo_model_path: str = "models/yolo_thermal_best.pt",
    output_dir: Optional[str] = None,
    conf: float = 0.25,
) -> dict:
    if not os.path.exists(image_path):
        return {"error": f"Image not found: {image_path}"}

    img = cv2.imread(image_path)
    if img is None:
        return {"error": f"Cannot read image: {image_path}"}

    filename = Path(image_path).name.lower()
    out_dir = output_dir or os.path.join(os.getcwd(), "analyzed_images")
    os.makedirs(out_dir, exist_ok=True)

    features = extract_features(img)
    boxes: List[dict] = []

    # 1) Primary Model: YOLO object detection (models/yolo_thermal_best.pt)
    yolo_result = yolo_detect(yolo_model_path, image_path, conf)
    if yolo_result is not None:
        boxes = yolo_result["boxes"]
        if boxes:
            det = yolo_result["det"]
        else:
            threshold_det = threshold_detect(features)
            if threshold_det.get("status") == "FAULT":
                threshold_det["source"] = "yolo_thermal_threshold"
                det = threshold_det
            else:
                det = {
                    "status": "NORMAL",
                    "severity": "NORMAL",
                    "fault_count": 0,
                    "primary_fault": "None",
                    "classes": "None",
                    "anomaly_score": 0.0,
                    "source": "yolo",
                }
    else:
        det = None

    # 2) Annotation lookup fallback
    if det is None:
        ann_map = load_annotations(annotations_path)
        boxes = ann_map.get(filename, [])
        if boxes:
            det = detection_from_boxes(boxes, "annotation_csv")

    # 3) Thermal feature threshold fallback
    if det is None:
        det = threshold_detect(features)

    if boxes:
        vis = draw_boxes(img, boxes)
    elif det["status"] == "FAULT":
        vis = draw_threshold_box(img, features)
    else:
        vis = make_heatmap(img)

    annotated_path = os.path.join(out_dir, "annotated_" + Path(image_path).name)
    heatmap_path = os.path.join(out_dir, "heatmap_" + Path(image_path).name)
    cv2.imwrite(annotated_path, vis)
    cv2.imwrite(heatmap_path, make_heatmap(img))

    det["panel_id"] = panel_id
    maintenance = predictive_maintenance(det, features, boxes)

    return {
        "status": det["status"],
        "severity": det["severity"],
        "panel_id": panel_id,
        "filename": Path(image_path).name,
        "fault_count": det["fault_count"],
        "primary_fault": det["primary_fault"],
        "classes": det["classes"],
        "source": det.get("source", "unknown"),
        "location_summary": maintenance["location_summary"],
        "recommendation": maintenance["recommendation"],
        "maintenance_priority": maintenance["maintenance_priority"],
        "risk_score": maintenance["risk_score"],
        "alert_message": maintenance["alert_message"],
        "boxes": boxes,
        "max_temp": round(features["max_temperature"], 2),
        "avg_temp": round(features["avg_temperature"], 2),
        "std_temp": round(features["std_temperature"], 2),
        "thermal_gradient": round(features["thermal_gradient"], 2),
        "hotspot_intensity": round(features["hotspot_intensity"], 2),
        "anomaly_score": det["anomaly_score"],
        "annotated_image": annotated_path,
        "heatmap_image": heatmap_path,
    }


def main():
    args = parse_args()
    res = process_thermal_image(
        image_path=args.image,
        panel_id=args.panel,
        annotations_path=args.annotations,
        model_path=args.model,
        yolo_model_path=args.yolo_model,
        output_dir=args.output_dir,
        conf=args.conf,
    )
    print(json.dumps(res))

    if boxes:
        vis = draw_boxes(img, boxes)
    elif det["status"] == "FAULT":
        vis = draw_threshold_box(img, features)
    else:
        vis = make_heatmap(img)

    annotated_path = os.path.join(output_dir, "annotated_" + Path(args.image).name)
    heatmap_path = os.path.join(output_dir, "heatmap_" + Path(args.image).name)
    cv2.imwrite(annotated_path, vis)
    cv2.imwrite(heatmap_path, make_heatmap(img))

    det["panel_id"] = args.panel
    maintenance = predictive_maintenance(det, features, boxes)

    result = {
        "status": det["status"],
        "severity": det["severity"],
        "panel_id": args.panel,
        "filename": Path(args.image).name,
        "fault_count": det["fault_count"],
        "primary_fault": det["primary_fault"],
        "classes": det["classes"],
        "source": det.get("source", "unknown"),
        "location_summary": maintenance["location_summary"],
        "recommendation": maintenance["recommendation"],
        "maintenance_priority": maintenance["maintenance_priority"],
        "risk_score": maintenance["risk_score"],
        "alert_message": maintenance["alert_message"],
        "boxes": boxes,
        "max_temp": round(features["max_temperature"], 2),
        "avg_temp": round(features["avg_temperature"], 2),
        "std_temp": round(features["std_temperature"], 2),
        "thermal_gradient": round(features["thermal_gradient"], 2),
        "hotspot_intensity": round(features["hotspot_intensity"], 2),
        "anomaly_score": det["anomaly_score"],
        "annotated_image": annotated_path,
        "heatmap_image": heatmap_path,
    }
    print(json.dumps(result))


if __name__ == "__main__":
    try:
        main()
    except Exception:
        print(json.dumps({"error": traceback.format_exc()}))
        sys.exit(1)
