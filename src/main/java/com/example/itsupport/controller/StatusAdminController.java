package com.example.itsupport.controller;

import com.example.itsupport.model.RecordStatus;
import com.example.itsupport.service.RecordStatusService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/statuses")
public class StatusAdminController {

    private final RecordStatusService statusService;

    public StatusAdminController(RecordStatusService statusService) {
        this.statusService = statusService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("statuses", statusService.findAll());
        return "statuses/list";
    }

    @GetMapping("/create")
    public String createForm(Model model) {
        model.addAttribute("statusItem", new RecordStatus());
        model.addAttribute("isEdit", false);
        return "statuses/form";
    }

    @PostMapping("/create")
    public String create(@Valid @ModelAttribute("statusItem") RecordStatus statusItem,
                         BindingResult result, Model model, RedirectAttributes ra) {
        if (result.hasErrors()) {
            model.addAttribute("isEdit", false);
            return "statuses/form";
        }
        if (statusService.codeExists(statusItem.getCode())) {
            result.rejectValue("code", "dup", "Status code already exists.");
            model.addAttribute("isEdit", false);
            return "statuses/form";
        }
        statusService.save(statusItem);
        ra.addFlashAttribute("successMsg", "Status '" + statusItem.getLabel() + "' created.");
        return "redirect:/admin/statuses";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model, RedirectAttributes ra) {
        return statusService.findById(id).map(s -> {
            model.addAttribute("statusItem", s);
            model.addAttribute("isEdit", true);
            return "statuses/form";
        }).orElseGet(() -> {
            ra.addFlashAttribute("errorMsg", "Status #" + id + " not found.");
            return "redirect:/admin/statuses";
        });
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("statusItem") RecordStatus statusItem,
                         BindingResult result, Model model, RedirectAttributes ra) {
        if (result.hasErrors()) {
            model.addAttribute("isEdit", true);
            return "statuses/form";
        }
        if (statusService.codeExistsForOther(statusItem.getCode(), id)) {
            result.rejectValue("code", "dup", "Status code already taken by another entry.");
            model.addAttribute("isEdit", true);
            return "statuses/form";
        }
        statusItem.setId(id);
        statusService.save(statusItem);
        ra.addFlashAttribute("successMsg", "Status '" + statusItem.getLabel() + "' updated.");
        return "redirect:/admin/statuses";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        statusService.findById(id).ifPresent(s -> {
            statusService.deleteById(id);
            ra.addFlashAttribute("successMsg", "Status '" + s.getLabel() + "' deleted.");
        });
        return "redirect:/admin/statuses";
    }
}
