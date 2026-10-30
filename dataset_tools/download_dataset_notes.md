# Larger Thermal Dataset Options

I cannot directly redistribute third-party Kaggle/Roboflow/Zenodo datasets inside this ZIP unless their license and access method explicitly allows redistribution. Use the sources below to expand the dataset legally.

## Good options

1. **Roboflow Thermal Image Fault Detection and Classification**  
   Around 710 open-source thermal/fault images. Export in YOLOv8 format if available.

2. **Roboflow Thermal Electrical Dataset**  
   Around 226 abnormal thermal/electrical images.

3. **Mendeley Thermal Image of Equipment / Kaggle mirror**  
   Thermal induction-motor condition-monitoring images. Good for classification/condition monitoring.

4. **Kaggle Electric Motor Thermal Image Fault Diagnosis**  
   Fault/no-fault thermal images for electric motor condition monitoring.

5. **Zenodo Thermal PV Panel Detection and Fault Detection Dataset**  
   Annotated thermal PV panel images. Good if you extend the project to solar/electrical panel thermal inspection.

## Recommended merge strategy

- Keep your original electrical-panel images as one dataset version.
- Convert every external dataset into YOLO format: `images/train`, `labels/train`, `images/val`, `labels/val`.
- Use consistent class names. Example:
  - hotspot
  - loose_connection
  - breaker
  - normal
  - electrical_fault
- Do not mix unrelated classes unless you map them carefully.
- Keep a `source` column/file so you know which image came from which dataset.

## Important

Removing `_annotations.csv` before training an object-detection model is bad. YOLO needs bounding-box labels. You may remove the CSV only after converting it into YOLO `.txt` labels or after training and saving `models/yolo_thermal_best.pt`.
