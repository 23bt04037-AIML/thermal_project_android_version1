import 'dart:convert';
import 'package:http/http.dart' as http;

import '../config/app_config.dart';
import '../models/alert_item.dart';
import '../models/dashboard_stats.dart';
import '../models/detection_result.dart';
import 'token_store.dart';

class ApiException implements Exception {
  final String message;
  ApiException(this.message);
  @override
  String toString() => message;
}

class AuthException implements Exception {
  final String message;
  AuthException([this.message = 'Session expired. Please log in again.']);
  @override
  String toString() => message;
}

class ApiService {
  final TokenStore tokenStore;
  ApiService(this.tokenStore);

  Uri _uri(String path) => Uri.parse('${AppConfig.apiBaseUrl}$path');

  Future<Map<String, String>> _headers({bool json = true}) async {
    final token = await tokenStore.getToken();
    return {
      if (json) 'Content-Type': 'application/json',
      if (token != null && token.isNotEmpty) 'Authorization': 'Bearer $token',
    };
  }

  dynamic _decode(http.Response response) {
    if (response.statusCode >= 200 && response.statusCode < 300) {
      if (response.body.isEmpty) return null;
      return jsonDecode(response.body);
    }
    if (response.statusCode == 401) {
      tokenStore.clear();
      throw AuthException('Session expired. Please log in again.');
    }
    try {
      final data = jsonDecode(response.body);
      if (data is Map && data.containsKey('detail')) {
        throw ApiException(data['detail']?.toString() ?? response.body);
      }
    } on ApiException {
      rethrow;
    } catch (_) {
      // ignore json parse error
    }
    throw ApiException('Request failed: ${response.statusCode} ${response.reasonPhrase}');
  }

  Future<void> login(String username, String password) async {
    final res = await http.post(
      _uri('/api/login'),
      headers: {'Content-Type': 'application/json'},
      body: jsonEncode({'username': username, 'password': password}),
    );
    final data = _decode(res);
    await tokenStore.saveSession(
      token: data['access_token'],
      username: data['username'],
      role: data['role'],
    );
  }

  Future<void> register(String username, String password, String role) async {
    final res = await http.post(
      _uri('/api/register'),
      headers: {'Content-Type': 'application/json'},
      body: jsonEncode({'username': username, 'password': password, 'role': role}),
    );
    final data = _decode(res);
    await tokenStore.saveSession(
      token: data['access_token'],
      username: data['username'],
      role: data['role'],
    );
  }

  Future<DashboardStats> fetchStats() async {
    final res = await http.get(_uri('/api/dashboard/stats'), headers: await _headers());
    return DashboardStats.fromJson(_decode(res));
  }

  Future<List<DetectionResult>> fetchHistory() async {
    final res = await http.get(_uri('/api/history'), headers: await _headers());
    final data = _decode(res) as List;
    return data.map((e) => DetectionResult.fromJson(e)).toList();
  }

  Future<List<AlertItem>> fetchAlerts() async {
    final res = await http.get(_uri('/api/alerts'), headers: await _headers());
    final data = _decode(res) as List;
    return data.map((e) => AlertItem.fromJson(e)).toList();
  }

  Future<void> resolveAlert(int id) async {
    final res = await http.post(_uri('/api/alerts/$id/resolve'), headers: await _headers());
    _decode(res);
  }

  Future<DetectionResult> predictBytes({required String panelId, required List<int> imageBytes, required String filename}) async {
    final req = http.MultipartRequest('POST', _uri('/api/predict'));
    req.headers.addAll(await _headers(json: false));
    req.fields['panel_id'] = panelId;
    req.files.add(http.MultipartFile.fromBytes('image', imageBytes, filename: filename));
    final streamed = await req.send();
    final res = await http.Response.fromStream(streamed);
    final data = _decode(res);
    return DetectionResult.fromJson(data);
  }

  Future<void> updateMaintenance({
    int? detectionId,
    required String panelId,
    required String priority,
    required String repairStatus,
    required String actionTaken,
    required String technician,
  }) async {
    final res = await http.post(
      _uri('/api/maintenance/update'),
      headers: await _headers(),
      body: jsonEncode({
        'detection_id': detectionId,
        'panel_id': panelId,
        'priority': priority,
        'repair_status': repairStatus,
        'action_taken': actionTaken,
        'technician': technician,
      }),
    );
    _decode(res);
  }

  Future<List<int>> downloadReportBytes(int detectionId) async {
    final token = await tokenStore.getToken();
    final res = await http.get(
      _uri('/api/report/$detectionId'),
      headers: {if (token != null) 'Authorization': 'Bearer $token'},
    );
    if (res.statusCode < 200 || res.statusCode >= 300) {
      throw ApiException('Report download failed');
    }
    return res.bodyBytes;
  }
}
