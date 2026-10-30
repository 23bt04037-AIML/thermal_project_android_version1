import 'package:flutter/material.dart';
import '../config/app_config.dart';
import '../models/detection_result.dart';
import '../services/api_service.dart';
import '../widgets/app_error.dart';
import '../widgets/status_chip.dart';
import 'maintenance_screen.dart';

class ResultScreen extends StatelessWidget {
  final ApiService api;
  final DetectionResult result;
  const ResultScreen({super.key, required this.api, required this.result});

  Future<void> _downloadReport(BuildContext context) async {
    if (result.id == null) {
      showAppSnack(context, 'Report is available after result is saved');
      return;
    }
    try {
      final bytes = await api.downloadReportBytes(result.id!);
      if (context.mounted) {
        showAppSnack(context, 'Report ready (${bytes.length} bytes). Download complete.');
      }
    } catch (e) {
      if (context.mounted) showAppSnack(context, e.toString());
    }
  }

  @override
  Widget build(BuildContext context) {
    final annotated = AppConfig.resolveUrl(result.annotatedImageUrl);
    final heatmap = AppConfig.resolveUrl(result.heatmapImageUrl);
    return Scaffold(
      appBar: AppBar(title: const Text('Detection Result')),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Row(children: [
                  Expanded(child: Text(result.panelId, style: Theme.of(context).textTheme.headlineSmall?.copyWith(fontWeight: FontWeight.bold))),
                  StatusChip(result.severity),
                ]),
                const SizedBox(height: 8),
                Text('Fault: ${result.primaryFault}'),
                Text('Status: ${result.status}'),
                Text('Confidence: ${(result.anomalyScore * 100).toStringAsFixed(1)}%'),
                Text('Risk Score: ${(result.riskScore * 100).toStringAsFixed(1)}%'),
                Text('Fault Count: ${result.faultCount}'),
                Text('Source: ${result.predictionSource ?? 'unknown'}'),
              ]),
            ),
          ),
          const SizedBox(height: 10),
          if (annotated.isNotEmpty) _ImageCard(title: 'Detected Fault Image', url: annotated),
          if (heatmap.isNotEmpty) _ImageCard(title: 'Heatmap Image', url: heatmap),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Text('Location', style: Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.bold)),
                const SizedBox(height: 6),
                Text(result.locationSummary ?? 'No location summary available.'),
                const Divider(height: 24),
                Text('Recommendation', style: Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.bold)),
                const SizedBox(height: 6),
                Text(result.recommendation ?? 'No recommendation available.'),
              ]),
            ),
          ),
          const SizedBox(height: 8),
          Row(children: [
            Expanded(
              child: OutlinedButton.icon(
                onPressed: () => _downloadReport(context),
                icon: const Icon(Icons.picture_as_pdf),
                label: const Text('PDF Report'),
              ),
            ),
            const SizedBox(width: 10),
            Expanded(
              child: FilledButton.icon(
                onPressed: () => Navigator.push(
                  context,
                  MaterialPageRoute(builder: (_) => MaintenanceScreen(api: api, detection: result)),
                ),
                icon: const Icon(Icons.build),
                label: const Text('Maintenance'),
              ),
            ),
          ]),
        ],
      ),
    );
  }
}

class _ImageCard extends StatelessWidget {
  final String title;
  final String url;
  const _ImageCard({required this.title, required this.url});

  @override
  Widget build(BuildContext context) {
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(12),
        child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
          Text(title, style: Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.bold)),
          const SizedBox(height: 10),
          GestureDetector(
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
                      child: Image.network(url, fit: BoxFit.contain),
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
            child: ClipRRect(
              borderRadius: BorderRadius.circular(14),
              child: Image.network(
                url,
                fit: BoxFit.cover,
                errorBuilder: (_, __, ___) => const SizedBox(
                  height: 120,
                  child: Center(child: Text('Image not available')),
                ),
              ),
            ),
          ),
        ]),
      ),
    );
  }
}
