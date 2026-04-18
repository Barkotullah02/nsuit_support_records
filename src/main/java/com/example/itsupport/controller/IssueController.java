package com.example.itsupport.controller;

import com.example.itsupport.model.Issue;
import com.example.itsupport.service.IssueService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/issues")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class IssueController {

    @Autowired
    private IssueService issueService;

    @GetMapping
    public String list(Model model) {
        model.addAttribute("issues", issueService.findAll());
        return "issues/list";
    }

    @GetMapping("/create")
    public String createForm(Model model) {
        model.addAttribute("issue", new Issue());
        model.addAttribute("isEdit", false);
        return "issues/form";
    }

    @PostMapping("/create")
    public String createSubmit(@Valid @ModelAttribute Issue issue,
                               BindingResult result,
                               RedirectAttributes redirectAttributes,
                               Model model) {
        if (issueService.existsByDescription(issue.getDescription())) {
            result.rejectValue("description", "error.issue", "This issue already exists");
        }

        if (result.hasErrors()) {
            model.addAttribute("isEdit", false);
            return "issues/form";
        }

        issueService.save(issue);
        redirectAttributes.addFlashAttribute("success", "Issue created successfully!");
        return "redirect:/admin/issues";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        return issueService.findById(id)
                .map(issue -> {
                    model.addAttribute("issue", issue);
                    model.addAttribute("isEdit", true);
                    return "issues/form";
                })
                .orElseGet(() -> {
                    redirectAttributes.addFlashAttribute("error", "Issue not found");
                    return "redirect:/admin/issues";
                });
    }

    @PostMapping("/{id}/edit")
    public String editSubmit(@PathVariable Long id,
                             @Valid @ModelAttribute Issue issue,
                             BindingResult result,
                             RedirectAttributes redirectAttributes,
                             Model model) {
        if (issueService.existsByDescriptionAndIdNot(issue.getDescription(), id)) {
            result.rejectValue("description", "error.issue", "This issue already exists");
        }

        if (result.hasErrors()) {
            model.addAttribute("isEdit", true);
            return "issues/form";
        }

        issue.setId(id);
        issueService.save(issue);
        redirectAttributes.addFlashAttribute("success", "Issue updated successfully!");
        return "redirect:/admin/issues";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            issueService.deleteById(id);
            redirectAttributes.addFlashAttribute("success", "Issue deleted successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to delete issue");
        }
        return "redirect:/admin/issues";
    }
}
