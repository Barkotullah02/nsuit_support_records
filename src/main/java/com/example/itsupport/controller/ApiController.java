package com.example.itsupport.controller;

import com.example.itsupport.service.IssueService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Lightweight REST endpoints for UI autocomplete features.
 */
@RestController
@RequestMapping("/api")
public class ApiController {

    private final IssueService issueService;

    public ApiController(IssueService issueService) {
        this.issueService = issueService;
    }

    /**
     * Returns up to 10 distinct issue descriptions from the issues table.
     * Requires at least 2 characters to trigger.
     * Only returns active issues.
     */
    @GetMapping("/issues")
    public List<String> issueAutocomplete(@RequestParam(defaultValue = "") String q) {
        if (q.isBlank() || q.length() < 2) return List.of();
        return issueService.findIssueAutocomplete(q);
    }
}
