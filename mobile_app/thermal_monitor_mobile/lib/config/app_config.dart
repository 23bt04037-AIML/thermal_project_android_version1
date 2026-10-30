import 'package:flutter/foundation.dart';

class AppConfig {
  static String? _customUrl;

  static void setCustomUrl(String? url) {
    if (url != null && url.trim().isNotEmpty) {
      String u = url.trim();
      if (!u.startsWith('http://') && !u.startsWith('https://')) {
        u = 'http://$u';
      }
      if (u.endsWith('/')) {
        u = u.substring(0, u.length - 1);
      }
      _customUrl = u;
    } else {
      _customUrl = null;
    }
  }

  static String get apiBaseUrl {
    if (_customUrl != null && _customUrl!.isNotEmpty) {
      return _customUrl!;
    }

    const envUrl = String.fromEnvironment('API_BASE_URL');
    if (envUrl.isNotEmpty) return envUrl;

    if (kIsWeb) {
      return 'http://127.0.0.1:8000';
    }

    // Default local Wi-Fi IP address for physical phone & PC testing
    return 'http://10.39.204.49:8000';
  }

  static String resolveUrl(String? path) {
    if (path == null || path.isEmpty) return '';
    if (path.startsWith('http')) return path;
    return '$apiBaseUrl$path';
  }
}

