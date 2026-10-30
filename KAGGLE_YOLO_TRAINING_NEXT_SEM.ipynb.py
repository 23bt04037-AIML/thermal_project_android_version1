# Kaggle notebook script for the next-semester thermal YOLO model
# 1) Upload this project ZIP as a Kaggle Dataset
# 2) Enable GPU: Notebook Settings > Accelerator > GPU T4
# 3) Run cells below one by one

# %%
import os, sys, zipfile, shutil, random
from pathlib import Path
print('Python:', sys.version)

# %%
!pip install -q ultralytics opencv-python pandas matplotlib pyyaml

# %%
INPUT_DIR = Path('/kaggle/input')
WORK_DIR = Path('/kaggle/working')
zip_files = list(INPUT_DIR.rglob('*.zip'))
print('ZIP files:', zip_files)
assert zip_files, 'Upload the upgraded project ZIP as a Kaggle dataset.'
EXTRACT_DIR = WORK_DIR / 'thermal_project_extracted'
EXTRACT_DIR.mkdir(parents=True, exist_ok=True)
with zipfile.ZipFile(zip_files[0], 'r') as z:
    z.extractall(EXTRACT_DIR)
print('Extracted:', EXTRACT_DIR)

# %%
yaml_files = list(EXTRACT_DIR.rglob('datasets/thermal_yolo_augmented/data.yaml'))
if not yaml_files:
    yaml_files = list(EXTRACT_DIR.rglob('data.yaml'))
assert yaml_files, 'data.yaml not found.'
DATA_YAML = yaml_files[0]
print('Using:', DATA_YAML)

# %%
import yaml
root = DATA_YAML.parent
fixed = {
    'path': str(root),
    'train': 'train/images',
    'val': 'val/images',
    'test': 'test/images',
    'names': ['breaker', 'hotspot', 'hotspot and loose connection'],
    'nc': 3,
}
FIXED_YAML = WORK_DIR / 'thermal_data_fixed.yaml'
FIXED_YAML.write_text(yaml.safe_dump(fixed, sort_keys=False))
print(FIXED_YAML.read_text())

# %%
for split in ['train','val','test']:
    imgs = list((root/split/'images').glob('*.*'))
    labs = list((root/split/'labels').glob('*.txt'))
    print(split, 'images=', len(imgs), 'labels=', len(labs))

# %%
from ultralytics import YOLO
model = YOLO('yolov8n.pt')  # use yolov8s.pt for better accuracy if GPU time allows
results = model.train(
    data=str(FIXED_YAML),
    epochs=80,
    imgsz=640,
    batch=16,
    patience=20,
    device=0,
    workers=2,
    project='/kaggle/working/runs',
    name='thermal_fault_yolov8',
    exist_ok=True,
)

# %%
BEST_MODEL = Path('/kaggle/working/runs/thermal_fault_yolov8/weights/best.pt')
assert BEST_MODEL.exists(), 'best.pt not found.'
trained = YOLO(str(BEST_MODEL))
metrics = trained.val(data=str(FIXED_YAML), imgsz=640, device=0)
print(metrics)

# %%
from IPython.display import Image, display
samples = list((root/'test'/'images').glob('*.*')) or list((root/'val'/'images').glob('*.*'))
samples = random.sample(samples, min(5, len(samples)))
trained.predict(source=[str(s) for s in samples], imgsz=640, conf=0.25, save=True, project='/kaggle/working/predictions', name='thermal_samples', exist_ok=True)
for img in list(Path('/kaggle/working/predictions/thermal_samples').glob('*.*'))[:5]:
    display(Image(filename=str(img)))

# %%
models_dir = Path('/kaggle/working/models')
models_dir.mkdir(exist_ok=True)
shutil.copy(BEST_MODEL, models_dir/'yolo_thermal_best.pt')
shutil.make_archive('/kaggle/working/thermal_yolo_trained_output', 'zip', models_dir)
print('Download: /kaggle/working/thermal_yolo_trained_output.zip')
