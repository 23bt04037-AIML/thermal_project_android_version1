class DashboardStats {
  final int totalDetections;
  final int criticalFaults;
  final int warningFaults;
  final int normalPanels;
  final int pendingRepairs;
  final int resolvedRepairs;
  final int openAlerts;
  final Map<String, int> severityDistribution;
  final Map<String, int> faultDistribution;

  DashboardStats({
    required this.totalDetections,
    required this.criticalFaults,
    required this.warningFaults,
    required this.normalPanels,
    required this.pendingRepairs,
    required this.resolvedRepairs,
    required this.openAlerts,
    required this.severityDistribution,
    required this.faultDistribution,
  });

  factory DashboardStats.empty() => DashboardStats(
        totalDetections: 0,
        criticalFaults: 0,
        warningFaults: 0,
        normalPanels: 0,
        pendingRepairs: 0,
        resolvedRepairs: 0,
        openAlerts: 0,
        severityDistribution: {},
        faultDistribution: {},
      );

  factory DashboardStats.fromJson(Map<String, dynamic> json) {
    Map<String, int> parseMap(dynamic value) {
      if (value is! Map) return {};
      return value.map((key, val) => MapEntry(key.toString(), int.tryParse(val.toString()) ?? 0));
    }

    int asInt(dynamic v) => v is int ? v : int.tryParse('$v') ?? 0;
    return DashboardStats(
      totalDetections: asInt(json['total_detections']),
      criticalFaults: asInt(json['critical_faults']),
      warningFaults: asInt(json['warning_faults']),
      normalPanels: asInt(json['normal_panels']),
      pendingRepairs: asInt(json['pending_repairs']),
      resolvedRepairs: asInt(json['resolved_repairs']),
      openAlerts: asInt(json['open_alerts']),
      severityDistribution: parseMap(json['severity_distribution']),
      faultDistribution: parseMap(json['fault_distribution']),
    );
  }
}
