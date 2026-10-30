#!/usr/bin/env python3
"""Create a larger YOLO dataset by augmenting images while keeping YOLO labels.

This script is intentionally dependency-light: OpenCV + NumPy only.
It creates brightness/contrast/noise/blur/flip variants and updates labels when horizontal flip is used.

Example:
    python dataset_tools/make_large_augmented_dataset.py \
        --input datasets/thermal_yolo_augmented \
        --output datasets/thermal_yolo_large_augmented \
        --copies 3
"""

import argparse
import random
import shutil
from pathlib import Path
import cv2
import numpy as np
import yaml

IMG_EXTS = {'.jpg', '.jpeg', '.png', '.bmp', '.tif', '.tiff'}


def parse_args():
    p = argparse.ArgumentParser()
    p.add_argument('--input', required=True, help='Input YOLO dataset folder with train/val/test')
    p.add_argument('--output', required=True, help='Output YOLO dataset folder')
    p.add_argument('--copies', type=int, default=3, help='Augmented copies per source image')
    p.add_argument('--seed', type=int, default=42)
    return p.parse_args()


def read_labels(path):
    if not path.exists():
        return []
    rows = []
    for line in path.read_text().splitlines():
        parts = line.strip().split()
        if len(parts) == 5:
            rows.append([int(parts[0]), *map(float, parts[1:])])
    return rows


def write_labels(path, rows):
    path.parent.mkdir(parents=True, exist_ok=True)
    with open(path, 'w') as f:
        for cls, x, y, w, h in rows:
            f.write(f'{cls} {x:.6f} {y:.6f} {w:.6f} {h:.6f}\n')


def augment(img, labels):
    out = img.copy()
    labs = [r[:] for r in labels]

    # Random brightness/contrast
    alpha = random.uniform(0.80, 1.25)
    beta = random.uniform(-18, 18)
    out = cv2.convertScaleAbs(out, alpha=alpha, beta=beta)

    # Slight blur or sharpen
    if random.random() < 0.35:
        out = cv2.GaussianBlur(out, (3, 3), 0)
    if random.random() < 0.30:
        kernel = np.array([[0, -1, 0], [-1, 5, -1], [0, -1, 0]])
        out = cv2.filter2D(out, -1, kernel)

    # Thermal noise
    if random.random() < 0.45:
        noise = np.random.normal(0, random.uniform(2, 8), out.shape).astype(np.int16)
        out = np.clip(out.astype(np.int16) + noise, 0, 255).astype(np.uint8)

    # Horizontal flip with label update
    if random.random() < 0.50:
        out = cv2.flip(out, 1)
        for row in labs:
            row[1] = 1.0 - row[1]

    return out, labs


def main():
    args = parse_args()
    random.seed(args.seed)
    np.random.seed(args.seed)

    inp = Path(args.input)
    out = Path(args.output)
    if out.exists():
        shutil.rmtree(out)
    out.mkdir(parents=True)

    names = ['breaker', 'hotspot', 'hotspot and loose connection']
    data_yaml = inp / 'data.yaml'
    if data_yaml.exists():
        try:
            data = yaml.safe_load(data_yaml.read_text()) or {}
            names = data.get('names', names)
        except Exception:
            pass

    total = 0
    for split in ['train', 'val', 'test']:
        in_img_dir = inp / split / 'images'
        in_lab_dir = inp / split / 'labels'
        out_img_dir = out / split / 'images'
        out_lab_dir = out / split / 'labels'
        out_img_dir.mkdir(parents=True, exist_ok=True)
        out_lab_dir.mkdir(parents=True, exist_ok=True)
        for img_path in sorted(in_img_dir.glob('*')):
            if img_path.suffix.lower() not in IMG_EXTS:
                continue
            lab_path = in_lab_dir / (img_path.stem + '.txt')
            labels = read_labels(lab_path)
            img = cv2.imread(str(img_path))
            if img is None:
                continue
            # Keep original
            shutil.copy2(img_path, out_img_dir / img_path.name)
            if lab_path.exists():
                shutil.copy2(lab_path, out_lab_dir / lab_path.name)
            total += 1
            # Augment only training split more heavily; val/test lightly
            copies = args.copies if split == 'train' else max(1, args.copies // 3)
            for i in range(copies):
                aug, aug_labels = augment(img, labels)
                new_name = f'{img_path.stem}_aug{i+1}{img_path.suffix}'
                cv2.imwrite(str(out_img_dir / new_name), aug)
                write_labels(out_lab_dir / f'{Path(new_name).stem}.txt', aug_labels)
                total += 1

    config = {
        'path': str(out.resolve()),
        'train': 'train/images',
        'val': 'val/images',
        'test': 'test/images',
        'nc': len(names),
        'names': names,
    }
    (out / 'data.yaml').write_text(yaml.safe_dump(config, sort_keys=False))
    print(f'Large augmented dataset created at: {out}')
    print(f'Total images written: {total}')
    print('Use this YAML for training:', out / 'data.yaml')


if __name__ == '__main__':
    main()
