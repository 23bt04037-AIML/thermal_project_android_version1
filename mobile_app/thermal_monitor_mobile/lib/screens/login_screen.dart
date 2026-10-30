import 'package:flutter/material.dart';
import '../config/app_config.dart';
import '../services/api_service.dart';
import '../services/token_store.dart';
import '../widgets/app_error.dart';
import '../widgets/server_settings_dialog.dart';
import 'main_navigation.dart';
import 'register_screen.dart';

class LoginScreen extends StatefulWidget {
  final ApiService api;
  final TokenStore tokenStore;
  const LoginScreen({super.key, required this.api, required this.tokenStore});

  @override
  State<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends State<LoginScreen> {
  final username = TextEditingController(text: 'admin');
  final password = TextEditingController(text: 'admin123');
  bool loading = false;

  Future<void> _login() async {
    setState(() => loading = true);
    try {
      await widget.api.login(username.text.trim(), password.text);
      if (!mounted) return;
      Navigator.pushReplacement(context, MaterialPageRoute(builder: (_) => MainNavigation(api: widget.api, tokenStore: widget.tokenStore)));
    } catch (e) {
      if (mounted) showAppSnack(context, e.toString());
    } finally {
      if (mounted) setState(() => loading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        actions: [
          IconButton(
            icon: const Icon(Icons.settings_ethernet),
            tooltip: 'Server Settings',
            onPressed: () => showServerSettingsDialog(
              context,
              widget.tokenStore,
              onSaved: () => setState(() {}),
            ),
          ),
        ],
      ),
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(24),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                Container(
                  width: 92,
                  height: 92,
                  decoration: BoxDecoration(
                    color: Theme.of(context).colorScheme.primaryContainer,
                    borderRadius: BorderRadius.circular(28),
                  ),
                  child: Icon(Icons.thermostat, size: 54, color: Theme.of(context).colorScheme.primary),
                ),
                const SizedBox(height: 22),
                Text('Thermal Monitor', style: Theme.of(context).textTheme.headlineMedium?.copyWith(fontWeight: FontWeight.bold)),
                const SizedBox(height: 6),
                Text('AI fault detection + predictive maintenance', textAlign: TextAlign.center, style: Theme.of(context).textTheme.bodyMedium),
                const SizedBox(height: 32),
                TextField(controller: username, decoration: const InputDecoration(labelText: 'Username', prefixIcon: Icon(Icons.person))),
                const SizedBox(height: 14),
                TextField(controller: password, obscureText: true, decoration: const InputDecoration(labelText: 'Password', prefixIcon: Icon(Icons.lock))),
                const SizedBox(height: 22),
                SizedBox(
                  width: double.infinity,
                  child: FilledButton.icon(
                    onPressed: loading ? null : _login,
                    icon: loading ? const SizedBox(width: 18, height: 18, child: CircularProgressIndicator(strokeWidth: 2)) : const Icon(Icons.login),
                    label: const Text('Login'),
                  ),
                ),
                TextButton(
                  onPressed: () => Navigator.push(context, MaterialPageRoute(builder: (_) => RegisterScreen(api: widget.api, tokenStore: widget.tokenStore))),
                  child: const Text('Create technician account'),
                ),
                const SizedBox(height: 16),
                GestureDetector(
                  onTap: () => showServerSettingsDialog(
                    context,
                    widget.tokenStore,
                    onSaved: () => setState(() {}),
                  ),
                  child: Row(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      const Icon(Icons.dns, size: 16, color: Colors.grey),
                      const SizedBox(width: 6),
                      Text(
                        'Server: ${AppConfig.apiBaseUrl}',
                        style: const TextStyle(fontSize: 12, color: Colors.grey, decoration: TextDecoration.underline),
                      ),
                    ],
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}
