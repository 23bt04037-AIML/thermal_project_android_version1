import 'package:flutter/material.dart';
import '../models/detection_result.dart';
import '../services/api_service.dart';
import '../widgets/app_error.dart';
import '../widgets/status_chip.dart';
import 'login_screen.dart';
import 'result_screen.dart';

class HistoryScreen extends StatefulWidget {
  final ApiService api;
  const HistoryScreen({super.key, required this.api});

  @override
  State<HistoryScreen> createState() => _HistoryScreenState();
}

class _HistoryScreenState extends State<HistoryScreen> {
  late Future<List<DetectionResult>> future;

  @override
  void initState() {
    super.initState();
    future = widget.api.fetchHistory();
  }

  Future<void> _refresh() async {
    setState(() {
      future = widget.api.fetchHistory();
    });
    try {
      await future;
    } on AuthException catch (e) {
      if (!mounted) return;
      showAppSnack(context, e.toString());
      Navigator.pushAndRemoveUntil(
        context,
        MaterialPageRoute(builder: (_) => LoginScreen(api: widget.api, tokenStore: widget.api.tokenStore)),
        (_) => false,
      );
    } catch (_) {}
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Detection History')),
      body: RefreshIndicator(
        onRefresh: _refresh,
        child: FutureBuilder<List<DetectionResult>>(
          future: future,
          builder: (context, snapshot) {
            if (snapshot.connectionState != ConnectionState.done) return const Center(child: CircularProgressIndicator());
            if (snapshot.hasError) return Center(child: Text(snapshot.error.toString()));
            final items = snapshot.data ?? [];
            if (items.isEmpty) return const Center(child: Text('No detection history yet'));
            return ListView.separated(
              padding: const EdgeInsets.all(12),
              itemCount: items.length,
              separatorBuilder: (_, __) => const SizedBox(height: 8),
              itemBuilder: (context, i) {
                final d = items[i];
                return Card(
                  child: ListTile(
                    leading: const CircleAvatar(child: Icon(Icons.thermostat)),
                    title: Text('${d.panelId} • ${d.primaryFault}', maxLines: 1, overflow: TextOverflow.ellipsis),
                    subtitle: Text('${d.detectionTime ?? ''}\nRisk ${(d.riskScore * 100).toStringAsFixed(0)}% • ${d.repairStatus ?? 'PENDING'}'),
                    isThreeLine: true,
                    trailing: StatusChip(d.severity),
                    onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => ResultScreen(api: widget.api, result: d))),
                  ),
                );
              },
            );
          },
        ),
      ),
    );
  }
}
