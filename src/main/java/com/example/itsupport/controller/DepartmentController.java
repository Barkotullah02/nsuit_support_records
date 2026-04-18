package com.example.itsupport.controller;

import com.example.itsupport.model.Department;
import com.example.itsupport.service.DepartmentService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/departments")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class DepartmentController {

    @Autowired
    private DepartmentService departmentService;

    @GetMapping
    public String list(Model model) {
        model.addAttribute("departments", departmentService.findAll());
        return "departments/list";
    }

    @GetMapping("/create")
    public String createForm(Model model) {
        model.addAttribute("department", new Department());
        model.addAttribute("isEdit", false);
        return "departments/form";
    }

    @PostMapping("/create")
    public String createSubmit(@Valid @ModelAttribute Department department,
                               BindingResult result,
                               RedirectAttributes redirectAttributes,
                               Model model) {
        if (departmentService.existsByName(department.getName())) {
            result.rejectValue("name", "error.department", "Department name already exists");
        }

        if (result.hasErrors()) {
            model.addAttribute("isEdit", false);
            return "departments/form";
        }

        departmentService.save(department);
        redirectAttributes.addFlashAttribute("success", "Department created successfully!");
        return "redirect:/admin/departments";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        return departmentService.findById(id)
                .map(dept -> {
                    model.addAttribute("department", dept);
                    model.addAttribute("isEdit", true);
                    return "departments/form";
                })
                .orElseGet(() -> {
                    redirectAttributes.addFlashAttribute("error", "Department not found");
                    return "redirect:/admin/departments";
                });
    }

    @PostMapping("/{id}/edit")
    public String editSubmit(@PathVariable Long id,
                             @Valid @ModelAttribute Department department,
                             BindingResult result,
                             RedirectAttributes redirectAttributes,
                             Model model) {
        if (departmentService.existsByNameAndIdNot(department.getName(), id)) {
            result.rejectValue("name", "error.department", "Department name already exists");
        }

        if (result.hasErrors()) {
            model.addAttribute("isEdit", true);
            return "departments/form";
        }

        department.setId(id);
        departmentService.save(department);
        redirectAttributes.addFlashAttribute("success", "Department updated successfully!");
        return "redirect:/admin/departments";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            departmentService.deleteById(id);
            redirectAttributes.addFlashAttribute("success", "Department deleted successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", 
                "Cannot delete department. It may be in use by team members.");
        }
        return "redirect:/admin/departments";
    }
}
