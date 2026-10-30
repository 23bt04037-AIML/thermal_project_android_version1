class DetectionResult {
  final int? id;
  final String panelId;
  final String filename;
  final String status;
  final String severity;
  final int faultCount;
  final String primaryFault;
  final String? detectedClasses;
  final String? locationSummary;
  final double maxTemperature;
  final double avgTemperature;
  final double anomalyScore;
  final double riskScore;
  final String? predictionSource;
  final String? maintenancePriority;
  final String? recommendation;
  final String? repairStatus;
  final String? annotatedImageUrl;
  final String? heatmapImageUrl;
  final String? detectionTime;

  DetectionResult({
    this.id,
    required this.panelId,
    required this.filename,
    required this.status,
    required this.severity,
    required this.faultCount,
    required this.primaryFault,
    this.detectedClasses,
    this.locationSummary,
    required this.maxTemperature,
    required this.avgTemperature,
    required this.anomalyScore,
    required this.riskScore,
    this.predictionSource,
    this.maintenancePriority,
    this.recommendation,
    this.repairStatus,
    this.annotatedImageUrl,
    this.heatmapImageUrl,
    this.detectionTime,
  });

  factory DetectionResult.fromJson(Map<String, dynamic> json) {
    double asDouble(dynamic v) => v == null ? 0.0 : (v as num).toDouble();
    return DetectionResult(
      id: json['id'],
      panelId: json['panel_id']?.toString() ?? 'UNKNOWN',
      filename: json['filename']?.toString() ?? '',
      status: json['status']?.toString() ?? 'UNKNOWN',
      severity: json['severity']?.toString() ?? 'UNKNOWN',
      faultCount: json['fault_count'] is int ? json['fault_count'] : int.tryParse('${json['fault_count']}') ?? 0,
      primaryFault: json['primary_fault']?.toString() ?? 'None',
      detectedClasses: json['detected_classes']?.toString(),
      locationSummary: json['location_summary']?.toString(),
      maxTemperature: asDouble(json['max_temperature']),
      avgTemperature: asDouble(json['avg_temperature']),
      anomalyScore: asDouble(json['anomaly_score']),
      riskScore: asDouble(json['risk_score']),
      predictionSource: json['prediction_source']?.toString(),
      maintenancePriority: json['maintenance_priority']?.toString(),
      recommendation: json['recommendation']?.toString(),
      repairStatus: json['repair_status']?.toString(),
      annotatedImageUrl: json['annotated_image_url']?.toString(),
      heatmapImageUrl: json['heatmap_image_url']?.toString(),
      detectionTime: json['detection_time']?.toString(),
    );
  }
}
