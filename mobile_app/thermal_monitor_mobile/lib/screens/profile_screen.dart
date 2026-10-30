import 'package:flutter/material.dart';
import '../config/app_config.dart';
import '../services/api_service.dart';
import '../services/token_store.dart';
import '../widgets/server_settings_dialog.dart';
import 'login_screen.dart';

class ProfileScreen extends StatefulWidget {
  final ApiService api;
  final TokenStore tokenStore;
  const ProfileScreen({super.key, required this.api, required this.tokenStore});

  @override
  State<ProfileScreen> createState() => _ProfileScreenState();
}

class _ProfileScreenState extends State<ProfileScreen> {
  String username = '';
  String role = '';

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    final u = await widget.tokenStore.getUsername();
    final r = await widget.tokenStore.getRole();
    setState(() {
      username = u ?? '';
      role = r ?? '';
    });
  }

  Future<void> _logout() async {
    await widget.tokenStore.clear();
    if (!mounted) return;
    Navigator.pushAndRemoveUntil(context, MaterialPageRoute(builder: (_) => LoginScreen(api: widget.api, tokenStore: widget.tokenStore)), (_) => false);
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Profile')),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          Card(
            child: Padding(
              padding: const EdgeInsets.all(18),
              child: Column(children: [
                const CircleAvatar(radius: 38, child: Icon(Icons.person, size: 42)),
                const SizedBox(height: 12),
                Text(username, style: Theme.of(context).textTheme.titleLarge?.copyWith(fontWeight: FontWeight.bold)),
                Text(role.toUpperCase()),
              ]),
            ),
          ),
          Card(
            child: Column(children: [
              ListTile(
                leading: const Icon(Icons.cloud),
                title: const Text('Backend API'),
                subtitle: Text(AppConfig.apiBaseUrl),
                trailing: const Icon(Icons.edit, size: 20),
                onTap: () => showServerSettingsDialog(
                  context,
                  widget.tokenStore,
                  onSaved: () => setState(() {}),
                ),
              ),
              const ListTile(leading: Icon(Icons.phone_android), title: Text('App Module'), subtitle: Text('Flutter mobile field inspection app')),
              const ListTile(leading: Icon(Icons.security), title: Text('Authentication'), subtitle: Text('Bearer token login with role support')),
            ]),
          ),
          const SizedBox(height: 16),
          FilledButton.tonalIcon(onPressed: _logout, icon: const Icon(Icons.logout), label: const Text('Logout')),
        ],
      ),
    );
  }
}
