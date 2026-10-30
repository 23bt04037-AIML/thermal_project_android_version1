import 'package:flutter/material.dart';
import '../models/detection_result.dart';
import '../services/api_service.dart';
import '../widgets/app_error.dart';

class MaintenanceScreen extends StatefulWidget {
  final ApiService api;
  final DetectionResult detection;
  const MaintenanceScreen({super.key, required this.api, required this.detection});

  @override
  State<MaintenanceScreen> createState() => _MaintenanceScreenState();
}

class _MaintenanceScreenState extends State<MaintenanceScreen> {
  String status = 'PENDING';
  String priority = 'HIGH';
  final technician = TextEditingController();
  final action = TextEditingController();
  bool loading = false;

  @override
  void initState() {
    super.initState();
    priority = widget.detection.maintenancePriority ?? 'HIGH';
    status = widget.detection.repairStatus == 'NOT_REQUIRED' ? 'PENDING' : (widget.detection.repairStatus ?? 'PENDING');
  }

  Future<void> _save() async {
    if (action.text.trim().isEmpty) {
      showAppSnack(context, 'Please enter action taken / remarks');
      return;
    }
    setState(() => loading = true);
    try {
      await widget.api.updateMaintenance(
        detectionId: widget.detection.id,
        panelId: widget.detection.panelId,
        priority: priority,
        repairStatus: status,
        actionTaken: action.text.trim(),
        technician: technician.text.trim().isEmpty ? 'Mobile Technician' : technician.text.trim(),
      );
      if (mounted) {
        showAppSnack(context, 'Maintenance status updated');
        Navigator.pop(context);
      }
    } catch (e) {
      if (mounted) showAppSnack(context, e.toString());
    } finally {
      if (mounted) setState(() => loading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Maintenance Update')),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          Card(
            child: ListTile(
              leading: const Icon(Icons.electrical_services),
              title: Text(widget.detection.panelId),
              subtitle: Text('${widget.detection.primaryFault} • ${widget.detection.severity}'),
            ),
          ),
          const SizedBox(height: 14),
          DropdownButtonFormField<String>(
            initialValue: priority,
            items: const ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'].map((e) => DropdownMenuItem(value: e, child: Text(e))).toList(),
            onChanged: (v) => setState(() => priority = v ?? priority),
            decoration: const InputDecoration(labelText: 'Priority'),
          ),
          const SizedBox(height: 14),
          DropdownButtonFormField<String>(
            initialValue: status,
            items: const ['PENDING', 'IN_PROGRESS', 'RESOLVED', 'REJECTED'].map((e) => DropdownMenuItem(value: e, child: Text(e))).toList(),
            onChanged: (v) => setState(() => status = v ?? status),
            decoration: const InputDecoration(labelText: 'Repair Status'),
          ),
          const SizedBox(height: 14),
          TextField(controller: technician, decoration: const InputDecoration(labelText: 'Technician Name')),
          const SizedBox(height: 14),
          TextField(controller: action, minLines: 4, maxLines: 6, decoration: const InputDecoration(labelText: 'Action Taken / Remarks')),
          const SizedBox(height: 22),
          FilledButton.icon(onPressed: loading ? null : _save, icon: const Icon(Icons.save), label: const Text('Save Maintenance')),
        ],
      ),
    );
  }
}
