package com.example.itsupport.controller;

import com.example.itsupport.model.AppUser;
import com.example.itsupport.model.Role;
import com.example.itsupport.service.ActivityLogService;
import com.example.itsupport.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Handles user management (Super Admin only).
 * All routes under /admin/** are protected by SecurityConfig.
 */
@Controller
@RequestMapping("/admin/users")
public class UserAdminController {

    private final UserService userService;
    private final ActivityLogService activityLogService;

    public UserAdminController(UserService userService, ActivityLogService activityLogService) {
        this.userService        = userService;
        this.activityLogService = activityLogService;
    }

    // ── List ──────────────────────────────────────────────────────────────────

    @GetMapping
    public String list(Model model) {
        model.addAttribute("users", userService.findAll());
        return "users/list";
    }

    // ── Create ────────────────────────────────────────────────────────────────

    @GetMapping("/create")
    public String createForm(Model model) {
        model.addAttribute("appUser", new AppUser());
        model.addAttribute("roles",   Role.values());
        return "users/create";
    }

    @PostMapping("/create")
    public String create(@Valid @ModelAttribute("appUser") AppUser appUser,
                         BindingResult result,
                         @RequestParam("rawPassword") String rawPassword,
                         Model model,
                         RedirectAttributes ra) {

        if (result.hasErrors()) {
            model.addAttribute("roles", Role.values());
            return "users/create";
        }
        if (rawPassword.isBlank()) {
            result.rejectValue("password", "error.appUser", "Password is required for new users.");
            model.addAttribute("roles", Role.values());
            return "users/create";
        }
        if (userService.usernameExists(appUser.getUsername())) {
            result.rejectValue("username", "error.appUser", "Username already taken.");
            model.addAttribute("roles", Role.values());
            return "users/create";
        }

        appUser.setPassword(userService.getPasswordEncoder().encode(rawPassword));
        userService.createUser(appUser);
        activityLogService.log(
            ActivityLogService.currentUser(), "USER_CREATED", "AppUser",
            appUser.getUsername(),
            "Created user '" + appUser.getUsername() + "' with role " + appUser.getRole());
        ra.addFlashAttribute("successMsg", "User '" + appUser.getUsername() + "' created.");
        return "redirect:/admin/users";
    }

    // ── Edit ──────────────────────────────────────────────────────────────────

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model, RedirectAttributes ra) {
        return userService.findById(id).map(user -> {
            model.addAttribute("appUser", user);
            model.addAttribute("roles",   Role.values());
            return "users/edit";
        }).orElseGet(() -> {
            ra.addFlashAttribute("errorMsg", "User #" + id + " not found.");
            return "redirect:/admin/users";
        });
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("appUser") AppUser appUser,
                         BindingResult result,
                         @RequestParam(value = "rawPassword", required = false) String rawPassword,
                         Model model,
                         RedirectAttributes ra) {

        if (result.hasErrors()) {
            model.addAttribute("roles", Role.values());
            return "users/edit";
        }
        if (userService.usernameExistsForOtherUser(appUser.getUsername(), id)) {
            result.rejectValue("username", "error.appUser", "Username already taken by another user.");
            model.addAttribute("roles", Role.values());
            return "users/edit";
        }

        appUser.setId(id);
        String oldRole = userService.findById(id).map(u -> u.getRole() != null ? u.getRole().name() : "?").orElse("?");
        userService.updateUser(appUser, rawPassword);
        activityLogService.logWithDiff(
            ActivityLogService.currentUser(), "USER_UPDATED", "AppUser",
            appUser.getUsername(),
            "Updated user '" + appUser.getUsername() + "'",
            "Role: " + oldRole,
            "Role: " + (appUser.getRole() != null ? appUser.getRole().name() : "?"));
        ra.addFlashAttribute("successMsg", "User '" + appUser.getUsername() + "' updated.");
        return "redirect:/admin/users";
    }

    // ── Toggle enabled / Delete ───────────────────────────────────────────────

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Long id, RedirectAttributes ra) {
        userService.findById(id).ifPresent(user -> {
            user.setEnabled(!user.isEnabled());
            userService.updateUser(user, null);
            activityLogService.log(
                ActivityLogService.currentUser(), "USER_TOGGLED", "AppUser",
                user.getUsername(),
                "User '" + user.getUsername() + "' " + (user.isEnabled() ? "enabled" : "disabled"));
            ra.addFlashAttribute("successMsg",
                    "User '" + user.getUsername() + "' " + (user.isEnabled() ? "enabled" : "disabled") + ".");
        });
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        userService.findById(id).ifPresent(user -> {
            activityLogService.log(
                ActivityLogService.currentUser(), "USER_DELETED", "AppUser",
                user.getUsername(),
                "Deleted user '" + user.getUsername() + "' (role: " + user.getRole() + ")");
            userService.deleteById(id);
            ra.addFlashAttribute("successMsg", "User '" + user.getUsername() + "' deleted.");
        });
        return "redirect:/admin/users";
    }
}
