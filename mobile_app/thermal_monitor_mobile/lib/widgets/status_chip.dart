import 'package:flutter/material.dart';

class StatusChip extends StatelessWidget {
  final String text;
  const StatusChip(this.text, {super.key});

  @override
  Widget build(BuildContext context) {
    final t = text.toUpperCase();
    final color = t.contains('CRITICAL')
        ? Colors.red
        : t.contains('WARNING') || t.contains('HIGH')
            ? Colors.orange
            : t.contains('NORMAL') || t.contains('RESOLVED')
                ? Colors.green
                : Colors.blueGrey;
    return Chip(
      label: Text(text, style: const TextStyle(color: Colors.white, fontWeight: FontWeight.w600)),
      backgroundColor: color,
      side: BorderSide.none,
    );
  }
}
