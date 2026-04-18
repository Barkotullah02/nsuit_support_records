package com.example.itsupport.controller;

import com.example.itsupport.dto.StatusCountDto;
import com.example.itsupport.service.RecordService;
import com.example.itsupport.service.RecordStatusService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

/**
 * Handles login, dashboard, and miscellaneous routes.
 */
@Controller
public class GeneralController {

    private final RecordService       recordService;
    private final RecordStatusService statusService;

    public GeneralController(RecordService recordService,
                              RecordStatusService statusService) {
        this.recordService = recordService;
        this.statusService = statusService;
    }

    @GetMapping("/")
    public String root() {
        return "redirect:/dashboard";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        long total = recordService.count();

        // Build one stat entry per status defined in the database
        List<StatusCountDto> statusStats = statusService.findAllActive().stream()
                .map(s -> new StatusCountDto(
                        s.getCode(),
                        s.getLabel(),
                        recordService.countByStatus(s.getCode()),
                        s.getBadgeBg(),
                        s.getBadgeText()))
                .toList();

        model.addAttribute("total",       total);
        model.addAttribute("statusStats", statusStats);
        return "dashboard";
    }

    @GetMapping("/access-denied")
    public String accessDenied() {
        return "access-denied";
    }
}
