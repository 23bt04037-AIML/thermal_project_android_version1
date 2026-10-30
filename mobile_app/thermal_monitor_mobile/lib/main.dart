import 'package:flutter/material.dart';

import 'config/app_config.dart';
import 'screens/login_screen.dart';
import 'screens/main_navigation.dart';
import 'services/api_service.dart';
import 'services/token_store.dart';

void main() async {
  WidgetsFlutterBinding.ensureInitialized();
  final tokenStore = TokenStore();
  final savedUrl = await tokenStore.getServerUrl();
  if (savedUrl != null && savedUrl.isNotEmpty) {
    AppConfig.setCustomUrl(savedUrl);
  }
  runApp(ThermalMonitorApp(tokenStore: tokenStore));
}

class ThermalMonitorApp extends StatelessWidget {
  final TokenStore tokenStore;
  const ThermalMonitorApp({super.key, required this.tokenStore});

  @override
  Widget build(BuildContext context) {
    final api = ApiService(tokenStore);
    return MaterialApp(
      title: 'Thermal Monitor',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        colorScheme: ColorScheme.fromSeed(seedColor: const Color(0xFFEF6C00), brightness: Brightness.light),
        useMaterial3: true,
        cardTheme: CardThemeData(
          elevation: 1,
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(18)),
        ),
        inputDecorationTheme: InputDecorationTheme(
          border: OutlineInputBorder(borderRadius: BorderRadius.circular(14)),
        ),
      ),
      home: FutureBuilder<String?>(
        future: tokenStore.getToken(),
        builder: (context, snapshot) {
          if (snapshot.connectionState != ConnectionState.done) {
            return const Scaffold(body: Center(child: CircularProgressIndicator()));
          }
          if (snapshot.data != null) {
            return MainNavigation(api: api, tokenStore: tokenStore);
          }
          return LoginScreen(api: api, tokenStore: tokenStore);
        },
      ),
    );
  }
}
