package com.codereview.report;

import com.codereview.exception.ApiException;
import com.codereview.review.ReviewDtos.IssueDto;
import com.codereview.review.ReviewDtos.ReviewDetail;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.io.ByteArrayOutputStream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Renders a review as a PDF with OpenPDF. All text is written as plain strings (no HTML), so AI output cannot inject markup. */
@Service
public class PdfReportService {
  private static final Font H1 = new Font(Font.HELVETICA, 18, Font.BOLD), H2 = new Font(Font.HELVETICA, 12, Font.BOLD), BODY = new Font(Font.HELVETICA, 9), MONO = new Font(Font.COURIER, 8);

  public byte[] render(ReviewDetail d) {
    try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      Document doc = new Document(PageSize.A4, 40, 40, 40, 40);
      PdfWriter.getInstance(doc, out);
      doc.open();
      doc.add(new Paragraph("Code Review Report", H1));
      doc.add(new Paragraph(d.fileName() + "  |  " + d.mode() + "  |  " + d.status(), BODY));
      PdfPTable t = new PdfPTable(2);
      t.setWidthPercentage(100);
      row(t, "Review ID", d.id().toString()); row(t, "Submitted", String.valueOf(d.createdAt())); row(t, "Completed", String.valueOf(d.completedAt()));
      row(t, "Total lines", String.valueOf(d.totalLines())); row(t, "Total issues", String.valueOf(d.totalIssues())); row(t, "Duration (ms)", String.valueOf(d.analysisDurationMs()));
      row(t, "Severity", String.valueOf(d.severityCounts())); row(t, "Category", String.valueOf(d.categoryCounts()));
      if (d.ai() != null) row(t, "AI", d.ai().provider() + " / " + d.ai().model() + " / tokens in=" + d.ai().inputTokens() + " out=" + d.ai().outputTokens() + " / " + d.ai().status());
      d.analyzers().forEach(a -> row(t, "Analyzer " + a.name(), a.status() + ", " + a.issueCount() + " issues, " + a.durationMs() + " ms"));
      doc.add(spaced(t));
      section(doc, "Summary", d.summary() == null ? "(none)" : d.summary());
      if (d.noIssuesMessage() != null) section(doc, "Result", d.noIssuesMessage());
      for (IssueDto i : d.issues()) {
        doc.add(new Paragraph("[" + i.severity() + "] " + i.title() + "  (" + i.category() + ", " + i.source() + ", lines " + i.startLine() + "-" + i.endLine() + ")", H2));
        field(doc, "Description", i.description()); field(doc, "Root cause", i.rootCause()); field(doc, "Potential impact", i.potentialImpact()); field(doc, "Evidence", i.evidence());
        field(doc, "Recommendation", i.recommendation());
        code(doc, "Original code", i.originalCode()); code(doc, "Suggested correction (replaces the lines above; not compiled or tested)", i.suggestedCode());
        if (!i.assumptions().isEmpty()) field(doc, "Assumptions", String.join("; ", i.assumptions()));
      }
      if (!d.recommendations().isEmpty()) section(doc, "Recommendations", String.join("\n- ", d.recommendations()));
      section(doc, "Limitations", "- " + String.join("\n- ", d.limitations()));
      doc.close();
      return out.toByteArray();
    } catch (Exception e) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "EXPORT_FAILED", "The PDF report could not be generated.");
    }
  }

  private static void row(PdfPTable t, String k, String v) { t.addCell(new PdfPCell(new Phrase(k, H2))); t.addCell(new PdfPCell(new Phrase(v == null ? "-" : v, BODY))); }
  private static Paragraph spaced(Element e) { Paragraph p = new Paragraph(); p.setSpacingBefore(8); p.add(e); return p; }
  private static void section(Document d, String title, String text) throws DocumentException { Paragraph h = new Paragraph(title, H2); h.setSpacingBefore(10); d.add(h); d.add(new Paragraph(text, BODY)); }
  private static void field(Document d, String k, String v) throws DocumentException { if (v != null && !v.isBlank()) d.add(new Paragraph(k + ": " + v, BODY)); }
  private static void code(Document d, String k, String v) throws DocumentException { if (v != null && !v.isBlank()) { d.add(new Paragraph(k + ":", BODY)); d.add(new Paragraph(v, MONO)); } }
}
