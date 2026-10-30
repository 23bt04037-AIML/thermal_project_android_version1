import 'package:flutter/material.dart';
import '../models/alert_item.dart';
import '../services/api_service.dart';
import '../widgets/app_error.dart';
import '../widgets/status_chip.dart';
import 'login_screen.dart';

class AlertsScreen extends StatefulWidget {
  final ApiService api;
  const AlertsScreen({super.key, required this.api});

  @override
  State<AlertsScreen> createState() => _AlertsScreenState();
}

class _AlertsScreenState extends State<AlertsScreen> {
  late Future<List<AlertItem>> future;

  @override
  void initState() {
    super.initState();
    future = widget.api.fetchAlerts();
  }

  Future<void> _refresh() async {
    setState(() {
      future = widget.api.fetchAlerts();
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

  Future<void> _resolve(AlertItem a) async {
    try {
      await widget.api.resolveAlert(a.id);
      await _refresh();
      if (mounted) showAppSnack(context, 'Alert for ${a.panelId} resolved');
    } on AuthException catch (e) {
      if (!mounted) return;
      showAppSnack(context, e.toString());
      Navigator.pushAndRemoveUntil(
        context,
        MaterialPageRoute(builder: (_) => LoginScreen(api: widget.api, tokenStore: widget.api.tokenStore)),
        (_) => false,
      );
    } catch (e) {
      if (mounted) showAppSnack(context, e.toString());
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Critical Alerts')),
      body: RefreshIndicator(
        onRefresh: _refresh,
        child: FutureBuilder<List<AlertItem>>(
          future: future,
          builder: (context, snapshot) {
            if (snapshot.connectionState != ConnectionState.done) return const Center(child: CircularProgressIndicator());
            if (snapshot.hasError) return Center(child: Text(snapshot.error.toString()));
            final items = snapshot.data ?? [];
            if (items.isEmpty) return const Center(child: Text('No active alerts'));
            return ListView.builder(
              padding: const EdgeInsets.all(12),
              itemCount: items.length,
              itemBuilder: (_, i) {
                final a = items[i];
                return Card(
                  child: Padding(
                    padding: const EdgeInsets.all(14),
                    child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                      Row(children: [Expanded(child: Text(a.panelId, style: const TextStyle(fontWeight: FontWeight.bold))), StatusChip(a.resolved ? 'RESOLVED' : a.severity)]),
                      const SizedBox(height: 8),
                      Text(a.message),
                      if (a.createdAt != null) Padding(padding: const EdgeInsets.only(top: 6), child: Text(a.createdAt!, style: Theme.of(context).textTheme.bodySmall)),
                      if (!a.resolved) Align(alignment: Alignment.centerRight, child: TextButton.icon(onPressed: () => _resolve(a), icon: const Icon(Icons.check), label: const Text('Mark resolved'))),
                    ]),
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
