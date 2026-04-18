package com.example.itsupport.controller;

import com.example.itsupport.model.SupportRecord;
import com.example.itsupport.service.ActivityLogService;
import com.example.itsupport.service.RecordAttachmentService;
import com.example.itsupport.service.RecordService;
import com.example.itsupport.service.RecordStatusService;
import com.example.itsupport.service.SemesterService;
import com.example.itsupport.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

/**
 * Handles all IT support record CRUD operations.
 *
 * Route access is enforced by SecurityConfig:
 *   GET  /records             - VIEWER, CREATOR, SUPER_ADMIN
 *   GET  /records/{id}        - VIEWER, CREATOR, SUPER_ADMIN
 *   GET  /records/create      - CREATOR, SUPER_ADMIN
 *   POST /records/save        - CREATOR, SUPER_ADMIN
 *   GET  /records/{id}/edit   - SUPER_ADMIN
 *   POST /records/{id}/update - SUPER_ADMIN
 *   POST /records/{id}/notes  - VIEWER, CREATOR, SUPER_ADMIN
 *   POST /records/{id}/delete - SUPER_ADMIN
 */
@Controller
@RequestMapping("/records")
public class RecordController {

    private final RecordService recordService;
    private final RecordAttachmentService recordAttachmentService;
    private final RecordStatusService recordStatusService;
    private final SemesterService semesterService;
    private final ActivityLogService activityLogService;
    private final UserService userService;

    public RecordController(RecordService recordService,
                            RecordAttachmentService recordAttachmentService,
                            RecordStatusService recordStatusService,
                            SemesterService semesterService,
                            ActivityLogService activityLogService,
                            UserService userService) {
        this.recordService       = recordService;
        this.recordAttachmentService = recordAttachmentService;
        this.recordStatusService = recordStatusService;
        this.semesterService     = semesterService;
        this.activityLogService  = activityLogService;
        this.userService         = userService;
    }

    // ── List ──────────────────────────────────────────────────────────────────

    @GetMapping
    public String list(Model model,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) String search,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        var records = recordService.findAll(status, search, fromDate, toDate);

        model.addAttribute("records",  records);
        model.addAttribute("statuses", recordStatusService.findAllActive());
        model.addAttribute("selectedStatus", status);
        model.addAttribute("search", search);
        model.addAttribute("fromDate", fromDate);
        model.addAttribute("toDate", toDate);
        return "records/list";
    }

    // ── Detail ────────────────────────────────────────────────────────────────

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model, RedirectAttributes ra) {
        return recordService.findById(id).map(record -> {
            model.addAttribute("record", record);
            model.addAttribute("hasAttachment", recordAttachmentService.hasAttachment(record));
            return "records/detail";
        }).orElseGet(() -> {
            ra.addFlashAttribute("errorMsg", "Record #" + id + " not found.");
            return "redirect:/records";
        });
    }

    @GetMapping("/{id}/attachment")
    public ResponseEntity<Resource> viewAttachment(@PathVariable Long id) {
        SupportRecord record = recordService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Record not found: " + id));
        Resource resource = recordAttachmentService.loadAsResource(record);
        String contentType = record.getAttachmentContentType() != null
                ? record.getAttachmentContentType()
                : MediaType.APPLICATION_OCTET_STREAM_VALUE;

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + record.getAttachmentOriginalName() + "\"")
                .contentType(MediaType.parseMediaType(contentType))
                .body(resource);
    }

    // POST /records/{id}/attachment  — replace or add attachment (all roles)
    @PostMapping("/{id}/attachment")
    public String updateAttachment(@PathVariable Long id,
                                   @RequestParam(name = "attachment", required = false) MultipartFile attachment,
                                   RedirectAttributes ra) {
        SupportRecord record = recordService.findById(id)
                .orElseGet(() -> { ra.addFlashAttribute("errorMsg", "Record #" + id + " not found."); return null; });
        if (record == null) return "redirect:/records";

        try {
            // deleteAttachment clears old file; storeAttachment saves the new one
            recordAttachmentService.deleteAttachment(record);
            recordAttachmentService.storeAttachment(record, attachment);
            recordService.saveRecord(record);
            activityLogService.log(
                ActivityLogService.currentUser(), "ATTACHMENT_UPDATED", "SupportRecord", id.toString(),
                "Attachment updated on record #" + id);
            ra.addFlashAttribute("successMsg", "Attachment updated successfully.");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMsg", "Could not update attachment: " + e.getMessage());
        }
        return "redirect:/records/" + id;
    }

    // POST /records/{id}/attachment/remove  — delete attachment (all roles)
    @PostMapping("/{id}/attachment/remove")
    public String removeAttachment(@PathVariable Long id, RedirectAttributes ra) {
        SupportRecord record = recordService.findById(id)
                .orElseGet(() -> { ra.addFlashAttribute("errorMsg", "Record #" + id + " not found."); return null; });
        if (record == null) return "redirect:/records";

        try {
            recordAttachmentService.deleteAttachment(record);
            recordService.saveRecord(record);
            activityLogService.log(
                ActivityLogService.currentUser(), "ATTACHMENT_REMOVED", "SupportRecord", id.toString(),
                "Attachment removed from record #" + id);
            ra.addFlashAttribute("successMsg", "Attachment removed.");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMsg", "Could not remove attachment: " + e.getMessage());
        }
        return "redirect:/records/" + id;
    }

    // ── Create ────────────────────────────────────────────────────────────────

    @GetMapping("/create")
    public String createForm(Model model, Authentication auth) {
        model.addAttribute("record",         new SupportRecord());
        model.addAttribute("statuses",       recordStatusService.findAllActive());
        model.addAttribute("todayRecords",   recordService.findTodayRecords());
        model.addAttribute("activeSemester", semesterService.findActive().orElse(null));
        model.addAttribute("currentCreatorDisplay", resolveCreatorDisplay(auth));
        return "records/create";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("record") SupportRecord record,
                       BindingResult result,
                       Model model,
                       RedirectAttributes ra,
                       Authentication auth,
                       @RequestParam(name = "attachment", required = false) MultipartFile attachment,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate recordDate) {
        if (result.hasErrors()) {
            model.addAttribute("statuses",       recordStatusService.findAllActive());
            model.addAttribute("todayRecords",   recordService.findTodayRecords());
            model.addAttribute("activeSemester", semesterService.findActive().orElse(null));
            model.addAttribute("currentCreatorDisplay", resolveCreatorDisplay(auth));
            return "records/create";
        }
        var activeSemester = semesterService.findActive();
        if (activeSemester.isEmpty()) {
            ra.addFlashAttribute("errorMsg", "No active semester. Please ask an admin to set one.");
            return "redirect:/records/create";
        }
        // Only SUPER_ADMIN may specify a custom date; all other roles always get today
        boolean isSuperAdmin = auth != null && auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).anyMatch("ROLE_SUPER_ADMIN"::equals);
        LocalDate effectiveDate = (isSuperAdmin && recordDate != null) ? recordDate : LocalDate.now();
        record.setCreatedBy(resolveCreatorDisplay(auth));
        try {
            recordAttachmentService.storeAttachment(record, attachment);
        } catch (Exception e) {
            model.addAttribute("statuses",       recordStatusService.findAllActive());
            model.addAttribute("todayRecords",   recordService.findTodayRecords());
            model.addAttribute("activeSemester", semesterService.findActive().orElse(null));
            model.addAttribute("currentCreatorDisplay", resolveCreatorDisplay(auth));
            model.addAttribute("errorMsg", e.getMessage());
            return "records/create";
        }
        recordService.create(record, activeSemester.get(), effectiveDate);
        activityLogService.log(
            ActivityLogService.currentUser(), "RECORD_CREATED", "SupportRecord",
            record.getSerial() != null ? record.getSerial().toString() : "?",
            "Ref: " + record.getReferenceNumber() + " | Issue: " + record.getIssue() +
            " | Name: " + record.getName() + " | Date: " + effectiveDate);
        ra.addFlashAttribute("successMsg", "Record saved successfully.");
        return "redirect:/records/create";
    }

    // ── Edit / Update ─────────────────────────────────────────────────────────

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model, RedirectAttributes ra) {
        return recordService.findById(id).map(record -> {
            model.addAttribute("record",   record);
            model.addAttribute("statuses", recordStatusService.findAllActive());
            return "records/edit";
        }).orElseGet(() -> {
            ra.addFlashAttribute("errorMsg", "Record #" + id + " not found.");
            return "redirect:/records";
        });
    }

    @PostMapping("/{id}/update")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("record") SupportRecord record,
                         BindingResult result,
                         Model model,
                         RedirectAttributes ra) {
        if (result.hasErrors()) {
            // Re-populate immutable display fields lost during form binding
            recordService.findById(id).ifPresent(existing -> {
                record.setSerial(existing.getSerial());
                record.setReferenceNumber(existing.getReferenceNumber());
                record.setSemester(existing.getSemester());
            });
            model.addAttribute("statuses", recordStatusService.findAllActive());
            return "records/edit";
        }
        // Capture old values before update for diff logging
        String oldIssue  = recordService.findById(id).map(SupportRecord::getIssue).orElse("");
        String oldStatus = recordService.findById(id).map(SupportRecord::getStatus).orElse("");
        recordService.update(id, record);
        activityLogService.logWithDiff(
            ActivityLogService.currentUser(), "RECORD_UPDATED", "SupportRecord", id.toString(),
            "Record #" + id + " updated",
            "Issue: " + oldIssue + " | Status: " + oldStatus,
            "Issue: " + record.getIssue() + " | Status: " + record.getStatus());
        ra.addFlashAttribute("successMsg", "Record #" + id + " updated successfully.");
        return "redirect:/records/" + id;
    }

    @PostMapping("/{id}/notes")
    public String updateNotes(@PathVariable Long id,
                              @RequestParam(required = false) String notes,
                              RedirectAttributes ra) {
        try {
            String oldNotes = recordService.findById(id).map(SupportRecord::getNotes).orElse("");
            recordService.updateNotes(id, notes);
            activityLogService.logWithDiff(
                ActivityLogService.currentUser(), "RECORD_NOTES_UPDATED", "SupportRecord", id.toString(),
                "Notes updated on record #" + id,
                oldNotes == null ? "" : oldNotes,
                notes == null ? "" : notes);
            ra.addFlashAttribute("successMsg", "Notes updated successfully.");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMsg", "Could not update notes for record #" + id + ".");
        }
        return "redirect:/records/" + id;
    }

    // ── Quick Status Update (all roles) ─────────────────────────────────────

    @PostMapping("/{id}/status")
    public String updateStatus(@PathVariable Long id,
                               @RequestParam String status,
                               HttpServletRequest request,
                               RedirectAttributes ra) {
        try {
            String oldStatus = recordService.findById(id).map(SupportRecord::getStatus).orElse("?");
            recordService.updateStatus(id, status);
            activityLogService.logWithDiff(
                ActivityLogService.currentUser(), "RECORD_STATUS_CHANGED", "SupportRecord", id.toString(),
                "Status changed on record #" + id, oldStatus, status);
            ra.addFlashAttribute("successMsg", "Status updated.");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMsg", "Could not update status for record #" + id + ".");
        }
        String referer = request.getHeader("Referer");
        return "redirect:" + (referer != null ? referer : "/records");
    }

    // ── Delete ────────────────────────────────────────────────────────────────

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        if (recordService.existsById(id)) {
            String ref = recordService.findById(id).map(SupportRecord::getReferenceNumber).orElse("?");
            recordService.deleteById(id);
            activityLogService.log(
                ActivityLogService.currentUser(), "RECORD_DELETED", "SupportRecord", id.toString(),
                "Deleted record #" + id + " (Ref: " + ref + ")");
            ra.addFlashAttribute("successMsg", "Record #" + id + " deleted.");
        } else {
            ra.addFlashAttribute("errorMsg", "Record #" + id + " not found.");
        }
        return "redirect:/records";
    }

    private String resolveCreatorDisplay(Authentication auth) {
        String username = (auth != null && auth.getName() != null && !auth.getName().isBlank())
                ? auth.getName()
                : "system";

        return userService.findByUsername(username)
                .map(user -> username + " (" + user.getFullName() + ")")
                .orElse(username);
    }
}
