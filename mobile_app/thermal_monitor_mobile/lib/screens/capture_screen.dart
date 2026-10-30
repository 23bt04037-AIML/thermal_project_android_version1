import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';
import 'package:image_picker/image_picker.dart';
import '../services/api_service.dart';
import '../widgets/app_error.dart';
import 'login_screen.dart';
import 'result_screen.dart';

class CaptureScreen extends StatefulWidget {
  final ApiService api;
  const CaptureScreen({super.key, required this.api});

  @override
  State<CaptureScreen> createState() => _CaptureScreenState();
}

class _CaptureScreenState extends State<CaptureScreen> {
  final panelId = TextEditingController(text: 'PNL-101');
  final picker = ImagePicker();
  XFile? _pickedFile;
  Uint8List? _imageBytes;
  bool loading = false;

  Future<void> _pick(ImageSource source) async {
    final picked = await picker.pickImage(source: source, imageQuality: 95);
    if (picked != null) {
      final bytes = await picked.readAsBytes();
      setState(() {
        _pickedFile = picked;
        _imageBytes = bytes;
      });
    }
  }

  Future<void> _predict() async {
    if (_imageBytes == null && _pickedFile == null) {
      showAppSnack(context, 'Please select or capture a thermal image first');
      return;
    }
    if (panelId.text.trim().isEmpty) {
      showAppSnack(context, 'Please enter panel ID');
      return;
    }
    setState(() => loading = true);
    try {
      final bytes = _imageBytes ?? await _pickedFile!.readAsBytes();
      final filename = _pickedFile?.name ?? 'thermal.jpg';
      final result = await widget.api.predictBytes(
        panelId: panelId.text.trim(),
        imageBytes: bytes,
        filename: filename,
      );
      if (!mounted) return;
      Navigator.push(
        context,
        MaterialPageRoute(
          builder: (_) => ResultScreen(api: widget.api, result: result),
        ),
      );
    } on AuthException catch (e) {
      if (!mounted) return;
      showAppSnack(context, e.toString());
      Navigator.pushAndRemoveUntil(
        context,
        MaterialPageRoute(
          builder: (_) => LoginScreen(api: widget.api, tokenStore: widget.api.tokenStore),
        ),
        (_) => false,
      );
    } on ApiException catch (e) {
      if (mounted) showAppSnack(context, e.toString());
    } catch (e) {
      if (mounted) showAppSnack(context, 'Error: $e');
    } finally {
      if (mounted) setState(() => loading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Detect Thermal Fault')),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          TextField(
            controller: panelId,
            decoration: const InputDecoration(
              labelText: 'Panel ID',
              prefixIcon: Icon(Icons.electrical_services),
            ),
          ),
          const SizedBox(height: 16),
          Container(
            height: 260,
            decoration: BoxDecoration(
              borderRadius: BorderRadius.circular(18),
              border: Border.all(color: Theme.of(context).dividerColor),
            ),
            clipBehavior: Clip.antiAlias,
            child: _imageBytes == null
                ? const Center(child: Text('No image selected'))
                : GestureDetector(
                    onTap: () => showDialog(
                      context: context,
                      builder: (context) => Dialog(
                        backgroundColor: Colors.transparent,
                        insetPadding: const EdgeInsets.all(10),
                        child: Stack(
                          alignment: Alignment.center,
                          children: [
                            InteractiveViewer(
                              panEnabled: true,
                              minScale: 1.0,
                              maxScale: 4.0,
                              child: Image.memory(_imageBytes!, fit: BoxFit.contain),
                            ),
                            Positioned(
                              top: 10,
                              right: 10,
                              child: IconButton(
                                icon: const Icon(Icons.close, color: Colors.white, size: 30),
                                onPressed: () => Navigator.of(context).pop(),
                              ),
                            ),
                          ],
                        ),
                      ),
                    ),
                    child: Image.memory(_imageBytes!, fit: BoxFit.cover),
                  ),
          ),
          const SizedBox(height: 16),
          Row(children: [
            if (!kIsWeb) ...[
              Expanded(
                child: OutlinedButton.icon(
                  onPressed: () => _pick(ImageSource.camera),
                  icon: const Icon(Icons.camera_alt),
                  label: const Text('Camera'),
                ),
              ),
              const SizedBox(width: 10),
            ],
            Expanded(
              child: OutlinedButton.icon(
                onPressed: () => _pick(ImageSource.gallery),
                icon: const Icon(Icons.photo_library),
                label: Text(kIsWeb ? 'Choose File' : 'Gallery'),
              ),
            ),
          ]),
          const SizedBox(height: 16),
          FilledButton.icon(
            onPressed: loading ? null : _predict,
            icon: loading
                ? const SizedBox(
                    width: 18,
                    height: 18,
                    child: CircularProgressIndicator(strokeWidth: 2),
                  )
                : const Icon(Icons.auto_fix_high),
            label: const Text('Run AI Fault Detection'),
          ),
          const SizedBox(height: 18),
          const Card(
            child: Padding(
              padding: EdgeInsets.all(16),
              child: Text(
                kIsWeb
                    ? 'Tip: Choose a thermal image file from your computer. The image is sent to the FastAPI backend where YOLO/predict.py analyzes it.'
                    : 'Tip: Capture thermal camera output clearly and keep the panel centered. The image is sent to FastAPI backend where YOLO/predict.py analyzes it.',
              ),
            ),
          ),
        ],
      ),
    );
  }
}
