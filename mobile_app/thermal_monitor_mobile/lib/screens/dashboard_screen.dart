import 'package:fl_chart/fl_chart.dart';
import 'package:flutter/material.dart';
import '../models/dashboard_stats.dart';
import '../services/api_service.dart';
import '../widgets/app_error.dart';
import '../widgets/stat_card.dart';
import 'login_screen.dart';

class DashboardScreen extends StatefulWidget {
  final ApiService api;
  const DashboardScreen({super.key, required this.api});

  @override
  State<DashboardScreen> createState() => _DashboardScreenState();
}

class _DashboardScreenState extends State<DashboardScreen> {
  late Future<DashboardStats> future;

  @override
  void initState() {
    super.initState();
    future = widget.api.fetchStats();
  }

  Future<void> _refresh() async {
    setState(() {
      future = widget.api.fetchStats();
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
      appBar: AppBar(title: const Text('Mobile Dashboard')),
      body: RefreshIndicator(
        onRefresh: _refresh,
        child: FutureBuilder<DashboardStats>(
          future: future,
          builder: (context, snapshot) {
            if (snapshot.connectionState != ConnectionState.done) {
              return const Center(child: CircularProgressIndicator());
            }
            final s = snapshot.data ?? DashboardStats.empty();
            return ListView(
              padding: const EdgeInsets.all(16),
              children: [
                Row(children: [
                  Expanded(child: StatCard(title: 'Total', value: '${s.totalDetections}', icon: Icons.fact_check_outlined)),
                  const SizedBox(width: 10),
                  Expanded(child: StatCard(title: 'Critical', value: '${s.criticalFaults}', icon: Icons.dangerous_outlined, color: Colors.red)),
                ]),
                Row(children: [
                  Expanded(child: StatCard(title: 'Warnings', value: '${s.warningFaults}', icon: Icons.warning_amber_rounded, color: Colors.orange)),
                  const SizedBox(width: 10),
                  Expanded(child: StatCard(title: 'Open Alerts', value: '${s.openAlerts}', icon: Icons.notifications_active_outlined, color: Colors.deepPurple)),
                ]),
                Row(children: [
                  Expanded(child: StatCard(title: 'Pending Repairs', value: '${s.pendingRepairs}', icon: Icons.build_circle_outlined, color: Colors.blueGrey)),
                  const SizedBox(width: 10),
                  Expanded(child: StatCard(title: 'Resolved', value: '${s.resolvedRepairs}', icon: Icons.verified_outlined, color: Colors.green)),
                ]),
                const SizedBox(height: 14),
                Card(
                  child: Padding(
                    padding: const EdgeInsets.all(16),
                    child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                      Text('Severity Distribution', style: Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.bold)),
                      const SizedBox(height: 18),
                      SizedBox(height: 190, child: _SeverityChart(data: s.severityDistribution)),
                    ]),
                  ),
                ),
                const SizedBox(height: 10),
                Card(
                  child: Padding(
                    padding: const EdgeInsets.all(16),
                    child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                      Text('Top Fault Types', style: Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.bold)),
                      const SizedBox(height: 8),
                      ...s.faultDistribution.entries.take(5).map((e) => ListTile(
                            dense: true,
                            leading: const Icon(Icons.bolt_outlined),
                            title: Text(e.key),
                            trailing: Text('${e.value}', style: const TextStyle(fontWeight: FontWeight.bold)),
                          )),
                      if (s.faultDistribution.isEmpty) const Text('No fault data yet. Upload thermal images to begin.'),
                    ]),
                  ),
                ),
              ],
            );
          },
        ),
      ),
    );
  }
}

class _SeverityChart extends StatelessWidget {
  final Map<String, int> data;
  const _SeverityChart({required this.data});

  @override
  Widget build(BuildContext context) {
    final entries = data.entries.where((e) => e.value > 0).toList();
    if (entries.isEmpty) return const Center(child: Text('No chart data available'));
    return PieChart(
      PieChartData(
        sectionsSpace: 2,
        centerSpaceRadius: 42,
        sections: entries.map((e) {
          final key = e.key.toUpperCase();
          final color = key.contains('CRITICAL')
              ? Colors.red
              : key.contains('WARNING')
                  ? Colors.orange
                  : key.contains('NORMAL')
                      ? Colors.green
                      : Colors.blueGrey;
          return PieChartSectionData(value: e.value.toDouble(), title: '${e.key}\n${e.value}', radius: 58, color: color, titleStyle: const TextStyle(color: Colors.white, fontSize: 11, fontWeight: FontWeight.bold));
        }).toList(),
      ),
    );
  }
}
