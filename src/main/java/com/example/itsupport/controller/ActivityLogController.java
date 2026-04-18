package com.example.itsupport.controller;

import com.example.itsupport.service.ActivityLogService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

/**
 * Activity / audit log viewer (SUPER_ADMIN only — enforced by SecurityConfig).
 *
 * GET  /admin/activity           — paginated list with filters
 */
@Controller
@RequestMapping("/admin/activity")
public class ActivityLogController {

    private final ActivityLogService activityLogService;

    public ActivityLogController(ActivityLogService activityLogService) {
        this.activityLogService = activityLogService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String actor,
                       @RequestParam(required = false) String action,
                       @RequestParam(defaultValue = "0")  int page,
                       @RequestParam(defaultValue = "50") int size,
                       Model model) {
        Pageable pageable = PageRequest.of(page, size);
        var logs = activityLogService.findFiltered(actor, action, pageable);

        model.addAttribute("logs",           logs);
        model.addAttribute("actors",         activityLogService.findDistinctActors());
        model.addAttribute("actions",        activityLogService.findDistinctActions());
        model.addAttribute("selectedActor",  actor);
        model.addAttribute("selectedAction", action);
        model.addAttribute("currentPage",    page);
        model.addAttribute("pageSize",       size);
        return "admin/activity-log";
    }
}
