#!/usr/bin/env python3
"""Create a YOLOv8 dataset from Roboflow-style _annotations.csv.

It can also create safe image augmentations with corrected bounding boxes.
Run from the project root:
    python dataset_tools/create_yolo_dataset.py --images thermal --annotations _annotations.csv --output datasets/thermal_yolo_augmented
"""

import argparse
import random
import shutil
from pathlib import Path

import cv2
import numpy as np
import pandas as pd


def parse_args():
    p = argparse.ArgumentParser()
    p.add_argument("--images", default="thermal", help="Folder containing thermal images")
    p.add_argument("--annotations", default="_annotations.csv", help="Roboflow CSV annotations")
    p.add_argument("--output", default="datasets/thermal_yolo_augmented", help="Output YOLO dataset folder")
    p.add_argument("--seed", type=int, default=42)
    p.add_argument("--no-augment", action="store_true", help="Only convert original images")
    return p.parse_args()


def clip_box(box):
    x1, y1, x2, y2 = box
    x1, x2 = sorted((max(0, min(1, x1)), max(0, min(1, x2))))
    y1, y2 = sorted((max(0, min(1, y1)), max(0, min(1, y2))))
    if x2 - x1 < 1e-5 or y2 - y1 < 1e-5:
        return None
    return [x1, y1, x2, y2]


def transform_boxes(boxes, transform):
    out = []
    for cls_id, box in boxes:
        x1, y1, x2, y2 = box
        if transform == "orig" or transform in {"bright", "dark", "noise"}:
            nb = [x1, y1, x2, y2]
        elif transform == "hflip":
            nb = [1 - x2, y1, 1 - x1, y2]
        elif transform == "vflip":
            nb = [x1, 1 - y2, x2, 1 - y1]
        elif transform == "rot90cw":
            nb = [1 - y2, x1, 1 - y1, x2]
        elif transform == "rot90ccw":
            nb = [y1, 1 - x2, y2, 1 - x1]
        else:
            nb = [x1, y1, x2, y2]
        nb = clip_box(nb)
        if nb:
            out.append((cls_id, nb))
    return out


def transform_image(img, transform):
    if transform == "hflip":
        return cv2.flip(img, 1)
    if transform == "vflip":
        return cv2.flip(img, 0)
    if transform == "rot90cw":
        return cv2.rotate(img, cv2.ROTATE_90_CLOCKWISE)
    if transform == "rot90ccw":
        return cv2.rotate(img, cv2.ROTATE_90_COUNTERCLOCKWISE)
    if transform == "bright":
        return cv2.convertScaleAbs(img, alpha=1.12, beta=12)
    if transform == "dark":
        return cv2.convertScaleAbs(img, alpha=0.88, beta=-8)
    if transform == "noise":
        noise = np.random.normal(0, 4, img.shape).astype(np.int16)
        return np.clip(img.astype(np.int16) + noise, 0, 255).astype(np.uint8)
    return img


def yolo_lines(boxes):
    lines = []
    for cls_id, (x1, y1, x2, y2) in boxes:
        xc = (x1 + x2) / 2
        yc = (y1 + y2) / 2
        bw = x2 - x1
        bh = y2 - y1
        lines.append(f"{cls_id} {xc:.6f} {yc:.6f} {bw:.6f} {bh:.6f}\n")
    return lines


def main():
    args = parse_args()
    random.seed(args.seed)
    np.random.seed(args.seed)

    img_dir = Path(args.images)
    ann_path = Path(args.annotations)
    out = Path(args.output)

    if not ann_path.exists():
        raise SystemExit(f"Annotation CSV not found: {ann_path}")
    if not img_dir.exists():
        raise SystemExit(f"Image folder not found: {img_dir}")

    df = pd.read_csv(ann_path)
    classes = sorted(df["class"].astype(str).unique().tolist())
    class_to_id = {c: i for i, c in enumerate(classes)}

    if out.exists():
        shutil.rmtree(out)
    for split in ["train", "val", "test"]:
        (out / "images" / split).mkdir(parents=True, exist_ok=True)
        (out / "labels" / split).mkdir(parents=True, exist_ok=True)

    filenames = sorted(df["filename"].unique().tolist())
    random.shuffle(filenames)
    n = len(filenames)
    train_cut = int(n * 0.70)
    val_cut = int(n * 0.90)
    split_map = {}
    for fn in filenames[:train_cut]:
        split_map[fn] = "train"
    for fn in filenames[train_cut:val_cut]:
        split_map[fn] = "val"
    for fn in filenames[val_cut:]:
        split_map[fn] = "test"

    transforms = ["orig"] if args.no_augment else ["orig", "hflip", "vflip", "bright", "dark", "noise"]
    written = 0

    grouped = df.groupby("filename")
    for filename, rows in grouped:
        src = img_dir / filename
        if not src.exists():
            print(f"Warning: missing image {src}")
            continue
        img = cv2.imread(str(src))
        if img is None:
            print(f"Warning: unreadable image {src}")
            continue
        h, w = img.shape[:2]
        boxes = []
        for _, r in rows.iterrows():
            cls_id = class_to_id[str(r["class"])]
            rw = float(r.get("width", w) or w)
            rh = float(r.get("height", h) or h)
            box = [float(r["xmin"]) / rw, float(r["ymin"]) / rh, float(r["xmax"]) / rw, float(r["ymax"]) / rh]
            box = clip_box(box)
            if box:
                boxes.append((cls_id, box))
        if not boxes:
            continue
        split = split_map[filename]
        stem = Path(filename).stem
        for t in transforms:
            aug_img = transform_image(img, t)
            aug_boxes = transform_boxes(boxes, t)
            if not aug_boxes:
                continue
            out_name = f"{stem}_{t}.jpg"
            cv2.imwrite(str(out / "images" / split / out_name), aug_img)
            with open(out / "labels" / split / f"{Path(out_name).stem}.txt", "w", encoding="utf-8") as f:
                f.writelines(yolo_lines(aug_boxes))
            written += 1

    data_yaml = out / "data.yaml"
    names_yaml = "\n".join([f"  {i}: '{name}'" for name, i in class_to_id.items()])
    data_yaml.write_text(
        f"path: {out.resolve()}\n"
        f"train: images/train\n"
        f"val: images/val\n"
        f"test: images/test\n"
        f"names:\n{names_yaml}\n",
        encoding="utf-8",
    )
    print(f"YOLO dataset created: {out}")
    print(f"Images written: {written}")
    print(f"Classes: {class_to_id}")
    print(f"Train with: python dataset_tools/train_yolo.py --data {out / 'data.yaml'}")


if __name__ == "__main__":
    main()
