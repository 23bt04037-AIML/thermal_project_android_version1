#!/usr/bin/env python3
"""Train a YOLOv8 object-detection model for thermal fault localization.

Install first:
    pip install ultralytics

Create dataset first:
    python dataset_tools/create_yolo_dataset.py

Train:
    python dataset_tools/train_yolo.py --data datasets/thermal_yolo_augmented/data.yaml --epochs 60

After training, copy the best model to the path used by Java/predict.py:
    copy runs\\detect\\thermal_fault_yolov8\\weights\\best.pt models\\yolo_thermal_best.pt
"""

import argparse
from pathlib import Path


def parse_args():
    p = argparse.ArgumentParser()
    p.add_argument("--data", default="datasets/thermal_yolo_augmented/data.yaml")
    p.add_argument("--model", default="yolov8n.pt", help="Use yolov8n.pt for fast training, yolov8s.pt for better accuracy")
    p.add_argument("--epochs", type=int, default=60)
    p.add_argument("--imgsz", type=int, default=640)
    p.add_argument("--batch", type=int, default=8)
    p.add_argument("--project", default="runs/detect")
    p.add_argument("--name", default="thermal_fault_yolov8")
    return p.parse_args()


def main():
    args = parse_args()
    if not Path(args.data).exists():
        raise SystemExit(f"data.yaml not found: {args.data}. Run create_yolo_dataset.py first.")
    from ultralytics import YOLO
    model = YOLO(args.model)
    model.train(
        data=args.data,
        epochs=args.epochs,
        imgsz=args.imgsz,
        batch=args.batch,
        project=args.project,
        name=args.name,
        patience=15,
        plots=True,
    )
    best = Path(args.project) / args.name / "weights" / "best.pt"
    print(f"Training complete. Best model: {best}")
    print("Copy it to: models/yolo_thermal_best.pt")


if __name__ == "__main__":
    main()
