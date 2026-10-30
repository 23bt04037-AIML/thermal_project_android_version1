class AlertItem {
  final int id;
  final int? detectionId;
  final String panelId;
  final String severity;
  final String message;
  final bool resolved;
  final String? createdAt;

  AlertItem({
    required this.id,
    this.detectionId,
    required this.panelId,
    required this.severity,
    required this.message,
    required this.resolved,
    this.createdAt,
  });

  factory AlertItem.fromJson(Map<String, dynamic> json) => AlertItem(
        id: json['id'] as int,
        detectionId: json['detection_id'],
        panelId: json['panel_id']?.toString() ?? 'UNKNOWN',
        severity: json['severity']?.toString() ?? 'UNKNOWN',
        message: json['message']?.toString() ?? '',
        resolved: json['resolved'] == true,
        createdAt: json['created_at']?.toString(),
      );
}
