import 'package:flutter/material.dart';
import 'package:http/http.dart' as http;
import '../config/app_config.dart';
import '../services/token_store.dart';
import 'app_error.dart';

class ServerSettingsDialog extends StatefulWidget {
  final TokenStore tokenStore;
  final VoidCallback? onSaved;
  const ServerSettingsDialog({super.key, required this.tokenStore, this.onSaved});

  @override
  State<ServerSettingsDialog> createState() => _ServerSettingsDialogState();
}

class _ServerSettingsDialogState extends State<ServerSettingsDialog> {
  late TextEditingController _urlController;
  bool _testing = false;
  String? _testResult;
  bool? _testSuccess;

  @override
  void initState() {
    super.initState();
    _urlController = TextEditingController(text: AppConfig.apiBaseUrl);
  }

  Future<void> _testConnection() async {
    setState(() {
      _testing = true;
      _testResult = null;
      _testSuccess = null;
    });
    var target = _urlController.text.trim();
    if (!target.startsWith('http://') && !target.startsWith('https://')) {
      target = 'http://$target';
    }
    if (target.endsWith('/')) {
      target = target.substring(0, target.length - 1);
    }

    try {
      final res = await http.get(Uri.parse('$target/')).timeout(const Duration(seconds: 4));
      if (res.statusCode == 200) {
        setState(() {
          _testSuccess = true;
          _testResult = 'Connection Successful! Server is online.';
        });
      } else {
        setState(() {
          _testSuccess = false;
          _testResult = 'Server returned HTTP ${res.statusCode}';
        });
      }
    } catch (e) {
      setState(() {
        _testSuccess = false;
        _testResult = 'Connection Failed: ${e.toString().split('\n').first}';
      });
    } finally {
      setState(() => _testing = false);
    }
  }

  Future<void> _save() async {
    final url = _urlController.text.trim();
    if (url.isEmpty) return;
    AppConfig.setCustomUrl(url);
    await widget.tokenStore.saveServerUrl(AppConfig.apiBaseUrl);
    if (!mounted) return;
    showAppSnack(context, 'Server URL updated to ${AppConfig.apiBaseUrl}');
    Navigator.pop(context);
    widget.onSaved?.call();
  }

  void _applyPreset(String preset) {
    setState(() {
      _urlController.text = preset;
    });
  }

  @override
  Widget build(BuildContext context) {
    return AlertDialog(
      title: const Row(
        children: [
          Icon(Icons.dns),
          SizedBox(width: 8),
          Text('Server Configuration'),
        ],
      ),
      content: SingleChildScrollView(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const Text('Enter your computer Wi-Fi IP address or server URL:'),
            const SizedBox(height: 12),
            TextField(
              controller: _urlController,
              decoration: const InputDecoration(
                labelText: 'Server Base URL',
                hintText: 'http://10.39.204.49:8000',
                prefixIcon: Icon(Icons.link),
              ),
            ),
            const SizedBox(height: 12),
            const Text('Presets:', style: TextStyle(fontWeight: FontWeight.bold, fontSize: 12)),
            const SizedBox(height: 6),
            Wrap(
              spacing: 6,
              runSpacing: 6,
              children: [
                ActionChip(
                  label: const Text('Wi-Fi (10.39.204.49)'),
                  onPressed: () => _applyPreset('http://10.39.204.49:8000'),
                ),
                ActionChip(
                  label: const Text('Emulator (10.0.2.2)'),
                  onPressed: () => _applyPreset('http://10.0.2.2:8000'),
                ),
                ActionChip(
                  label: const Text('Localhost (127.0.0.1)'),
                  onPressed: () => _applyPreset('http://127.0.0.1:8000'),
                ),
              ],
            ),
            if (_testResult != null) ...[
              const SizedBox(height: 12),
              Container(
                padding: const EdgeInsets.all(10),
                decoration: BoxDecoration(
                  color: (_testSuccess == true) ? Colors.green.shade50 : Colors.red.shade50,
                  borderRadius: BorderRadius.circular(8),
                  border: Border.all(color: (_testSuccess == true) ? Colors.green : Colors.red),
                ),
                child: Row(
                  children: [
                    Icon((_testSuccess == true) ? Icons.check_circle : Icons.error,
                        color: (_testSuccess == true) ? Colors.green : Colors.red, size: 20),
                    const SizedBox(width: 8),
                    Expanded(
                      child: Text(
                        _testResult!,
                        style: TextStyle(
                            fontSize: 12,
                            color: (_testSuccess == true) ? Colors.green.shade900 : Colors.red.shade900),
                      ),
                    ),
                  ],
                ),
              ),
            ],
          ],
        ),
      ),
      actions: [
        OutlinedButton(
          onPressed: _testing ? null : _testConnection,
          child: _testing
              ? const SizedBox(width: 16, height: 16, child: CircularProgressIndicator(strokeWidth: 2))
              : const Text('Test Connection'),
        ),
        FilledButton(
          onPressed: _save,
          child: const Text('Save'),
        ),
      ],
    );
  }
}

void showServerSettingsDialog(BuildContext context, TokenStore tokenStore, {VoidCallback? onSaved}) {
  showDialog(
    context: context,
    builder: (_) => ServerSettingsDialog(tokenStore: tokenStore, onSaved: onSaved),
  );
}
