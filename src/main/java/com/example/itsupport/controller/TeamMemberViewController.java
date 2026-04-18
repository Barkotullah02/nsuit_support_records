package com.example.itsupport.controller;

import com.example.itsupport.service.SupportTeamMemberService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Read-only team member list accessible to all authenticated users (VIEWER, CREATOR, SUPER_ADMIN).
 * Admin CRUD operations remain at /admin/team-members (SUPER_ADMIN only).
 */
@Controller
@RequestMapping("/team-members")
public class TeamMemberViewController {

    private final SupportTeamMemberService teamMemberService;

    public TeamMemberViewController(SupportTeamMemberService teamMemberService) {
        this.teamMemberService = teamMemberService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("teamMembers", teamMemberService.findAll());
        return "team-members/list";
    }
}
