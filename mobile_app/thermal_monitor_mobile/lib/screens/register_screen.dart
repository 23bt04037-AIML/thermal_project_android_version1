import 'package:flutter/material.dart';
import '../services/api_service.dart';
import '../services/token_store.dart';
import '../widgets/app_error.dart';
import 'main_navigation.dart';

class RegisterScreen extends StatefulWidget {
  final ApiService api;
  final TokenStore tokenStore;
  const RegisterScreen({super.key, required this.api, required this.tokenStore});

  @override
  State<RegisterScreen> createState() => _RegisterScreenState();
}

class _RegisterScreenState extends State<RegisterScreen> {
  final username = TextEditingController();
  final password = TextEditingController();
  String role = 'technician';
  bool loading = false;

  Future<void> _register() async {
    setState(() => loading = true);
    try {
      await widget.api.register(username.text.trim(), password.text, role);
      if (!mounted) return;
      Navigator.pushAndRemoveUntil(context, MaterialPageRoute(builder: (_) => MainNavigation(api: widget.api, tokenStore: widget.tokenStore)), (_) => false);
    } catch (e) {
      if (mounted) showAppSnack(context, e.toString());
    } finally {
      if (mounted) setState(() => loading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Register')),
      body: ListView(
        padding: const EdgeInsets.all(20),
        children: [
          TextField(controller: username, decoration: const InputDecoration(labelText: 'Username')),
          const SizedBox(height: 14),
          TextField(controller: password, obscureText: true, decoration: const InputDecoration(labelText: 'Password')),
          const SizedBox(height: 14),
          DropdownButtonFormField<String>(
            initialValue: role,
            items: const [
              DropdownMenuItem(value: 'technician', child: Text('Technician')),
              DropdownMenuItem(value: 'viewer', child: Text('Viewer')),
              DropdownMenuItem(value: 'admin', child: Text('Admin')),
            ],
            onChanged: (v) => setState(() => role = v ?? 'technician'),
            decoration: const InputDecoration(labelText: 'Role'),
          ),
          const SizedBox(height: 24),
          FilledButton(onPressed: loading ? null : _register, child: const Text('Create Account')),
        ],
      ),
    );
  }
}
