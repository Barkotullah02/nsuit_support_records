package com.example.itsupport.controller;

import com.example.itsupport.dto.IssueCountDto;
import com.example.itsupport.dto.StatusCountDto;
import com.example.itsupport.model.Semester;
import com.example.itsupport.service.SemesterReportService;
import com.example.itsupport.service.SemesterService;
import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.*;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.awt.*;
import java.io.OutputStream;
import java.util.List;
import java.util.Optional;

/**
 * Semester Progress Report — accessible by all authenticated users.
 *
 * GET  /reports/semester           — semester selector page
 * GET  /reports/semester/{id}      — full web report with charts
 * GET  /reports/semester/{id}/pdf  — PDF download
 */
@Controller
@RequestMapping("/reports/semester")
public class SemesterReportController {

    private final SemesterService        semesterService;
    private final SemesterReportService  reportService;

    public SemesterReportController(SemesterService semesterService,
                                    SemesterReportService reportService) {
        this.semesterService = semesterService;
        this.reportService   = reportService;
    }

    // ── Selector page ─────────────────────────────────────────────────────────

    @GetMapping
    public String selectSemester(Model model) {
        model.addAttribute("semesters", semesterService.findAll());
        return "reports/semester-select";
    }

    // ── Web report ────────────────────────────────────────────────────────────

    @GetMapping("/{id}")
    public String report(@PathVariable Long id, Model model, RedirectAttributes ra) {
        Optional<Semester> semOpt = semesterService.findById(id);
        if (semOpt.isEmpty()) {
            ra.addFlashAttribute("errorMsg", "Semester not found.");
            return "redirect:/reports/semester";
        }
        Semester sem = semOpt.get();
        List<IssueCountDto>  issues   = reportService.getIssueFrequency(id);
        List<StatusCountDto> statuses = reportService.getStatusBreakdown(id);
        long total = reportService.getTotalCount(id);

        model.addAttribute("semester",   sem);
        model.addAttribute("semesters",  semesterService.findAll());
        model.addAttribute("issues",     issues);
        model.addAttribute("statuses",   statuses);
        model.addAttribute("total",      total);
        return "reports/semester";
    }

    // ── PDF export ────────────────────────────────────────────────────────────

    @GetMapping("/{id}/pdf")
    public void exportPdf(@PathVariable Long id,
                          HttpServletResponse response) throws Exception {
        Optional<Semester> semOpt = semesterService.findById(id);
        if (semOpt.isEmpty()) {
            response.sendError(404, "Semester not found");
            return;
        }
        Semester sem = semOpt.get();
        List<IssueCountDto>  issues   = reportService.getIssueFrequency(id);
        List<StatusCountDto> statuses = reportService.getStatusBreakdown(id);
        long total = reportService.getTotalCount(id);

        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"report-" + sem.getName().replaceAll("[^a-zA-Z0-9]", "_") + ".pdf\"");

        OutputStream out = response.getOutputStream();

        Document doc = new Document(PageSize.A4, 50, 50, 60, 60);
        PdfWriter.getInstance(doc, out);
        doc.open();

        // ── Fonts ────────────────────────────────────────────────────────────
        Font titleFont    = new Font(Font.HELVETICA, 18, Font.BOLD, new Color(0x3b, 0x34, 0x2a));
        Font headingFont  = new Font(Font.HELVETICA, 13, Font.BOLD, new Color(0x3b, 0x34, 0x2a));
        Font labelFont    = new Font(Font.HELVETICA, 10, Font.BOLD, Color.WHITE);
        Font normalFont   = new Font(Font.HELVETICA, 10, Font.NORMAL, new Color(0x37, 0x41, 0x51));
        Font mutedFont    = new Font(Font.HELVETICA, 9, Font.NORMAL, new Color(0x6b, 0x72, 0x80));

        // ── Title block ──────────────────────────────────────────────────────
        Paragraph title = new Paragraph("Semester Progress Report", titleFont);
        title.setAlignment(Element.ALIGN_CENTER);
        doc.add(title);

        Paragraph subTitle = new Paragraph(sem.getName(), headingFont);
        subTitle.setAlignment(Element.ALIGN_CENTER);
        subTitle.setSpacingBefore(4);
        doc.add(subTitle);

        Paragraph totalP = new Paragraph("Total Records: " + total, mutedFont);
        totalP.setAlignment(Element.ALIGN_CENTER);
        totalP.setSpacingBefore(4);
        totalP.setSpacingAfter(16);
        doc.add(totalP);

        // ── Status Summary Table ─────────────────────────────────────────────
        Paragraph statusHead = new Paragraph("Status Summary", headingFont);
        statusHead.setSpacingAfter(6);
        doc.add(statusHead);

        PdfPTable statusTable = new PdfPTable(3);
        statusTable.setWidthPercentage(100);
        statusTable.setWidths(new float[]{ 3f, 2f, 2f });

        // Header row
        for (String h : new String[]{ "Status", "Count", "% of Total" }) {
            PdfPCell cell = new PdfPCell(new Phrase(h, labelFont));
            cell.setBackgroundColor(new Color(0x3b, 0x34, 0x2a));
            cell.setPadding(7);
            cell.setBorderColor(Color.WHITE);
            statusTable.addCell(cell);
        }
        for (StatusCountDto s : statuses) {
            statusTable.addCell(styledCell(s.getLabel(), normalFont, new Color(0xf9, 0xf6, 0xf0)));
            statusTable.addCell(styledCell(String.valueOf(s.getCount()), normalFont, Color.WHITE));
            String pct = total > 0
                ? String.format("%.1f%%", (s.getCount() * 100.0 / total))
                : "0.0%";
            statusTable.addCell(styledCell(pct, normalFont, new Color(0xf9, 0xf6, 0xf0)));
        }
        statusTable.setSpacingAfter(18);
        doc.add(statusTable);

        // ── Issue Frequency Table ────────────────────────────────────────────
        Paragraph issueHead = new Paragraph("Issue Frequency (Top " + issues.size() + ")", headingFont);
        issueHead.setSpacingAfter(6);
        doc.add(issueHead);

        PdfPTable issueTable = new PdfPTable(2);
        issueTable.setWidthPercentage(100);
        issueTable.setWidths(new float[]{ 5f, 2f });

        for (String h : new String[]{ "Issue", "Count" }) {
            PdfPCell cell = new PdfPCell(new Phrase(h, labelFont));
            cell.setBackgroundColor(new Color(0x3b, 0x34, 0x2a));
            cell.setPadding(7);
            cell.setBorderColor(Color.WHITE);
            issueTable.addCell(cell);
        }
        boolean alt = false;
        for (IssueCountDto i : issues) {
            Color bg = alt ? new Color(0xf9, 0xf6, 0xf0) : Color.WHITE;
            issueTable.addCell(styledCell(i.getLabel(), normalFont, bg));
            issueTable.addCell(styledCell(String.valueOf(i.getCount()), normalFont, bg));
            alt = !alt;
        }
        if (issues.isEmpty()) {
            PdfPCell empty = new PdfPCell(new Phrase("No records in this semester.", mutedFont));
            empty.setColspan(2);
            empty.setPadding(8);
            issueTable.addCell(empty);
        }
        doc.add(issueTable);

        doc.close();
        out.flush();
    }

    private static PdfPCell styledCell(String text, Font font, Color bg) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bg);
        cell.setPadding(6);
        cell.setBorderColor(new Color(0xe5, 0xe7, 0xeb));
        return cell;
    }
}
