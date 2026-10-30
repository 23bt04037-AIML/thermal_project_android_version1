package com.example.thermal;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

public class ReportGenerator {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static void generateHTMLReport(List<Result> results, File outputFile) throws IOException {
        long critical = results.stream().filter(r -> "CRITICAL".equalsIgnoreCase(r.getSeverity())).count();
        long warning  = results.stream().filter(r -> "WARNING".equalsIgnoreCase(r.getSeverity())).count();
        long normal   = results.stream().filter(r -> "NORMAL".equalsIgnoreCase(r.getSeverity())).count();

        Map<String, Long> faultTypes = results.stream()
                .filter(r -> !"None".equals(r.getPrimaryFaultType()))
                .collect(Collectors.groupingBy(Result::getPrimaryFaultType, Collectors.counting()));

        String reportTime = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy  HH:mm"));
        String user = Main.getCurrentUser() != null ? Main.getCurrentUser().getUsername() : "Unknown";

        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html lang='en'><head>\n<meta charset='UTF-8'>\n");
        sb.append("<title>Thermal Detection Report</title>\n<style>\n");
        sb.append("body{font-family:'Consolas',monospace;background:#0d1117;color:#e6edf3;margin:0;padding:24px;}\n");
        sb.append(".header{background:#161b22;border-bottom:2px solid #30363d;padding:20px 28px;margin-bottom:24px;}\n");
        sb.append(".title{font-size:24px;color:#00fff5;font-weight:bold;margin:0;} .subtitle{font-size:11px;color:#ff6b35;letter-spacing:2px;margin:6px 0 0;} .meta{color:#8b949e;font-size:12px;margin-top:8px;}\n");
        sb.append(".cards{display:flex;gap:16px;margin-bottom:24px;flex-wrap:wrap;} .card{background:#161b22;border:1px solid #30363d;border-radius:6px;padding:16px 24px;min-width:140px;}\n");
        sb.append(".card-title{font-size:10px;color:#8b949e;letter-spacing:1px;margin-bottom:6px;} .card-value{font-size:28px;font-weight:bold;} .critical{color:#f85149;border-color:#f85149;} .warning{color:#f0883e;border-color:#f0883e;} .normal{color:#3fb950;border-color:#3fb950;} .cyan{color:#00fff5;}\n");
        sb.append("table{width:100%;border-collapse:collapse;font-size:12px;background:#0d1117;} th{background:#161b22;color:#00fff5;padding:10px 12px;text-align:left;border-bottom:2px solid #30363d;font-size:11px;letter-spacing:1px;} td{padding:9px 12px;border-bottom:1px solid #21262d;color:#c9d1d9;vertical-align:top;}\n");
        sb.append(".badge{padding:3px 8px;border-radius:3px;font-size:10px;font-weight:bold;} .badge-critical{background:#f8514922;color:#f85149;border:1px solid #f85149;} .badge-warning{background:#f0883e22;color:#f0883e;border:1px solid #f0883e;} .badge-normal{background:#3fb95022;color:#3fb950;border:1px solid #3fb950;}\n");
        sb.append(".section{background:#161b22;border:1px solid #30363d;border-radius:6px;padding:20px;margin-bottom:24px;} .section-title{color:#ff6b35;font-size:14px;font-weight:bold;margin:0 0 14px;} footer{text-align:center;color:#484f58;font-size:11px;margin-top:32px;border-top:1px solid #30363d;padding-top:16px;}\n");
        sb.append("</style></head><body>\n");

        sb.append("<div class='header'><h1 class='title'>🔥 AI-BASED THERMAL FAULT DETECTION REPORT</h1><p class='subtitle'>NEXT SEMESTER UPGRADE | YOLO + PREDICTIVE MAINTENANCE</p>");
        sb.append("<p class='meta'>Generated: ").append(reportTime).append(" &nbsp;|&nbsp; Operator: ").append(user).append(" &nbsp;|&nbsp; Records: ").append(results.size()).append("</p></div>\n");
        sb.append("<div class='cards'>")
          .append("<div class='card'><div class='card-title'>TOTAL ANALYZED</div><div class='card-value cyan'>").append(results.size()).append("</div></div>")
          .append("<div class='card critical'><div class='card-title'>CRITICAL</div><div class='card-value'>").append(critical).append("</div></div>")
          .append("<div class='card warning'><div class='card-title'>WARNING</div><div class='card-value'>").append(warning).append("</div></div>")
          .append("<div class='card normal'><div class='card-title'>NORMAL</div><div class='card-value'>").append(normal).append("</div></div></div>\n");

        if (!faultTypes.isEmpty()) {
            sb.append("<div class='section'><h2 class='section-title'>⚡ FAULT TYPE SUMMARY</h2><table><tr><th>FAULT TYPE</th><th>COUNT</th></tr>\n");
            faultTypes.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed()).forEach(e -> sb.append("<tr><td>").append(escape(e.getKey())).append("</td><td>").append(e.getValue()).append("</td></tr>\n"));
            sb.append("</table></div>\n");
        }

        sb.append("<div class='section'><h2 class='section-title'>📋 DETECTION HISTORY</h2><table>\n");
        sb.append("<tr><th>#</th><th>PANEL</th><th>FILE</th><th>SEVERITY</th><th>FAULT</th><th>LOCATION</th><th>RISK</th><th>PRIORITY</th><th>RECOMMENDATION</th></tr>\n");
        int idx = 1;
        for (Result r : results) {
            String sev = r.getSeverity().toUpperCase();
            String badgeClass = switch (sev) { case "CRITICAL" -> "badge-critical"; case "WARNING" -> "badge-warning"; default -> "badge-normal"; };
            sb.append("<tr><td>").append(idx++).append("</td><td>").append(escape(r.getPanelId())).append("</td><td>").append(escape(r.getFilename())).append("</td>")
              .append("<td><span class='badge ").append(badgeClass).append("'>").append(sev).append("</span></td>")
              .append("<td>").append(escape(r.getPrimaryFaultType())).append("</td><td>").append(escape(r.getLocationSummary())).append("</td>")
              .append("<td>").append(String.format("%.0f%%", r.getRiskScore()*100)).append("</td><td>").append(escape(r.getMaintenancePriority())).append("</td>")
              .append("<td>").append(escape(r.getRecommendation())).append("</td></tr>\n");
        }
        sb.append("</table></div><footer>Thermal Predictive Maintenance System | ").append(reportTime).append("</footer></body></html>\n");
        try (FileWriter fw = new FileWriter(outputFile)) { fw.write(sb.toString()); }
    }

    public static void generatePDFReport(List<Result> results, File outputFile, File originalImage, File detectedImage, File heatmapImage) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                float y = 800;
                drawText(cs, PDType1Font.HELVETICA_BOLD, 16, 40, y, "AI-Based Thermal Fault Detection & Predictive Maintenance Report"); y -= 24;
                drawText(cs, PDType1Font.HELVETICA, 10, 40, y, "Generated: " + LocalDateTime.now().format(FMT)); y -= 20;
                drawText(cs, PDType1Font.HELVETICA, 10, 40, y, "Records: " + results.size() + " | Operator: " + (Main.getCurrentUser()!=null?Main.getCurrentUser().getUsername():"Unknown")); y -= 28;

                Result latest = results.isEmpty() ? null : results.get(0);
                if (latest != null) {
                    drawText(cs, PDType1Font.HELVETICA_BOLD, 12, 40, y, "Latest Detection Summary"); y -= 18;
                    y = drawWrapped(cs, "Panel: " + latest.getPanelId() + " | File: " + latest.getFilename(), 40, y, 520, 10); y -= 4;
                    y = drawWrapped(cs, "Fault: " + latest.getPrimaryFaultType() + " | Severity: " + latest.getSeverity() + " | Confidence: " + String.format("%.1f%%", latest.getAnomalyScore()*100), 40, y, 520, 10); y -= 4;
                    y = drawWrapped(cs, "Location: " + latest.getLocationSummary(), 40, y, 520, 10); y -= 4;
                    y = drawWrapped(cs, "Risk: " + String.format("%.0f%%", latest.getRiskScore()*100) + " | Maintenance Priority: " + latest.getMaintenancePriority(), 40, y, 520, 10); y -= 4;
                    y = drawWrapped(cs, "Recommendation: " + latest.getRecommendation(), 40, y, 520, 10); y -= 12;
                }

                float imageY = y - 150;
                drawImageIfExists(doc, cs, originalImage, 40, imageY, 160, 120, "Original");
                drawImageIfExists(doc, cs, heatmapImage, 220, imageY, 160, 120, "Heatmap");
                drawImageIfExists(doc, cs, detectedImage, 400, imageY, 160, 120, "Detected Faults");
                y = imageY - 28;

                long critical = results.stream().filter(r -> "CRITICAL".equalsIgnoreCase(r.getSeverity())).count();
                long warning = results.stream().filter(r -> "WARNING".equalsIgnoreCase(r.getSeverity())).count();
                long normal = results.stream().filter(r -> "NORMAL".equalsIgnoreCase(r.getSeverity())).count();
                drawText(cs, PDType1Font.HELVETICA_BOLD, 12, 40, y, "Analytics Summary"); y -= 18;
                drawText(cs, PDType1Font.HELVETICA, 10, 40, y, "Total: " + results.size() + " | Critical: " + critical + " | Warning: " + warning + " | Normal: " + normal); y -= 24;

                drawText(cs, PDType1Font.HELVETICA_BOLD, 11, 40, y, "Recent History"); y -= 16;
                int count = 0;
                for (Result r : results) {
                    if (count++ >= 12 || y < 60) break;
                    String line = (count) + ". " + r.getPanelId() + " | " + r.getSeverity() + " | " + r.getPrimaryFaultType() + " | " + (r.getTime()!=null?r.getTime().format(FMT):"");
                    y = drawWrapped(cs, line, 40, y, 520, 9); y -= 4;
                }
            }
            doc.save(outputFile);
        }
    }

    private static void drawText(PDPageContentStream cs, PDType1Font font, int size, float x, float y, String text) throws IOException {
        cs.beginText(); cs.setFont(font, size); cs.newLineAtOffset(x, y); cs.showText(safePdf(text)); cs.endText();
    }

    private static float drawWrapped(PDPageContentStream cs, String text, float x, float y, float width, int size) throws IOException {
        String safe = safePdf(text);
        int maxChars = Math.max(45, (int)(width / (size * 0.52)));
        while (safe.length() > maxChars) {
            int cut = safe.lastIndexOf(' ', maxChars);
            if (cut < 20) cut = maxChars;
            drawText(cs, PDType1Font.HELVETICA, size, x, y, safe.substring(0, cut));
            safe = safe.substring(cut).trim();
            y -= size + 4;
        }
        drawText(cs, PDType1Font.HELVETICA, size, x, y, safe);
        return y - size - 2;
    }

    private static void drawImageIfExists(PDDocument doc, PDPageContentStream cs, File img, float x, float y, float w, float h, String caption) throws IOException {
        drawText(cs, PDType1Font.HELVETICA_BOLD, 9, x, y + h + 8, caption);
        if (img != null && img.exists()) {
            PDImageXObject pdImage = PDImageXObject.createFromFileByContent(img, doc);
            cs.drawImage(pdImage, x, y, w, h);
        } else {
            drawText(cs, PDType1Font.HELVETICA, 8, x, y + 55, "Image not available");
        }
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String safePdf(String s) {
        if (s == null) return "";
        return s.replace("•", "-").replace("→", "->").replace("–", "-").replace("—", "-").replace("°", " deg ").replace("🔥", "").replace("⚠", "").replace("📋", "").replace("📊", "").replace("⚡", "");
    }
}
