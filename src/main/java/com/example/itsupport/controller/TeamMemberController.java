package com.example.itsupport.controller;

import com.example.itsupport.model.SupportTeamMember;
import com.example.itsupport.service.DepartmentService;
import com.example.itsupport.service.SupportTeamMemberService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/team-members")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class TeamMemberController {

    @Autowired
    private SupportTeamMemberService teamMemberService;

    @Autowired
    private DepartmentService departmentService;

    @GetMapping
    public String list(Model model) {
        model.addAttribute("teamMembers", teamMemberService.findAll());
        return "team-members/list";
    }

    @GetMapping("/create")
    public String createForm(Model model) {
        model.addAttribute("teamMember", new SupportTeamMember());
        model.addAttribute("departments", departmentService.findActive());
        model.addAttribute("isEdit", false);
        return "team-members/form";
    }

    @PostMapping("/create")
    public String createSubmit(@Valid @ModelAttribute SupportTeamMember teamMember,
                               BindingResult result,
                               RedirectAttributes redirectAttributes,
                               Model model) {
        if (result.hasErrors()) {
            model.addAttribute("isEdit", false);
            model.addAttribute("departments", departmentService.findActive());
            return "team-members/form";
        }

        teamMemberService.save(teamMember);
        redirectAttributes.addFlashAttribute("success", "Team member created successfully!");
        return "redirect:/admin/team-members";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        return teamMemberService.findById(id)
                .map(member -> {
                    model.addAttribute("teamMember", member);
                    model.addAttribute("departments", departmentService.findActive());
                    model.addAttribute("isEdit", true);
                    return "team-members/form";
                })
                .orElseGet(() -> {
                    redirectAttributes.addFlashAttribute("error", "Team member not found");
                    return "redirect:/admin/team-members";
                });
    }

    @PostMapping("/{id}/edit")
    public String editSubmit(@PathVariable Long id,
                             @Valid @ModelAttribute SupportTeamMember teamMember,
                             BindingResult result,
                             RedirectAttributes redirectAttributes,
                             Model model) {
        if (result.hasErrors()) {
            model.addAttribute("isEdit", true);
            model.addAttribute("departments", departmentService.findActive());
            return "team-members/form";
        }

        teamMember.setId(id);
        teamMemberService.save(teamMember);
        redirectAttributes.addFlashAttribute("success", "Team member updated successfully!");
        return "redirect:/admin/team-members";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            teamMemberService.deleteById(id);
            redirectAttributes.addFlashAttribute("success", "Team member deleted successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to delete team member");
        }
        return "redirect:/admin/team-members";
    }
}
