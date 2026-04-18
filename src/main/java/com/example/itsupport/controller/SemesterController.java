package com.example.itsupport.controller;

import com.example.itsupport.model.Semester;
import com.example.itsupport.service.SemesterService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/semesters")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class SemesterController {

    private final SemesterService semesterService;

    public SemesterController(SemesterService semesterService) {
        this.semesterService = semesterService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("semesters", semesterService.findAll());
        model.addAttribute("activeSemester", semesterService.findActive().orElse(null));
        return "semesters/list";
    }

    @GetMapping("/create")
    public String createForm(Model model) {
        model.addAttribute("semester", new Semester());
        model.addAttribute("isEdit", false);
        return "semesters/form";
    }

    @PostMapping("/create")
    public String createSubmit(@Valid @ModelAttribute Semester semester,
                               BindingResult result,
                               RedirectAttributes ra,
                               Model model) {
        if (semesterService.existsByName(semester.getName())) {
            result.rejectValue("name", "error.semester", "A semester with this name already exists");
        }
        if (result.hasErrors()) {
            model.addAttribute("isEdit", false);
            return "semesters/form";
        }
        semesterService.save(semester);
        ra.addFlashAttribute("success", "Semester created successfully!");
        return "redirect:/admin/semesters";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model, RedirectAttributes ra) {
        return semesterService.findById(id).map(s -> {
            model.addAttribute("semester", s);
            model.addAttribute("isEdit", true);
            return "semesters/form";
        }).orElseGet(() -> {
            ra.addFlashAttribute("error", "Semester not found");
            return "redirect:/admin/semesters";
        });
    }

    @PostMapping("/{id}/edit")
    public String editSubmit(@PathVariable Long id,
                             @Valid @ModelAttribute Semester semester,
                             BindingResult result,
                             RedirectAttributes ra,
                             Model model) {
        if (semesterService.existsByNameAndIdNot(semester.getName(), id)) {
            result.rejectValue("name", "error.semester", "A semester with this name already exists");
        }
        if (result.hasErrors()) {
            model.addAttribute("isEdit", true);
            return "semesters/form";
        }
        semester.setId(id);
        semesterService.save(semester);
        ra.addFlashAttribute("success", "Semester updated successfully!");
        return "redirect:/admin/semesters";
    }

    /** Sets exactly one semester as active; deactivates all others. */
    @PostMapping("/{id}/set-active")
    public String setActive(@PathVariable Long id, RedirectAttributes ra) {
        semesterService.setActive(id);
        ra.addFlashAttribute("success", "Active semester updated!");
        return "redirect:/admin/semesters";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            semesterService.deleteById(id);
            ra.addFlashAttribute("success", "Semester deleted.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Cannot delete semester — it may have associated records.");
        }
        return "redirect:/admin/semesters";
    }
}
