package com.example.helpdesk.web;

import com.example.helpdesk.domain.Role;
import com.example.helpdesk.dto.UserForm;
import com.example.helpdesk.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class UserController {

    private final UserService users;

    public UserController(UserService users) {
        this.users = users;
    }

    @GetMapping("/users")
    public String list(Model model) {
        model.addAttribute("users", users.findAll());
        return "users/list";
    }

    @GetMapping("/users/new")
    public String newForm(Model model) {
        model.addAttribute("userForm", new UserForm());
        model.addAttribute("roles", Role.values());
        return "users/form";
    }

    @PostMapping("/users")
    public String create(@Valid @ModelAttribute("userForm") UserForm form, BindingResult result,
                         Model model, RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                users.create(form);
                ra.addFlashAttribute("success", "Utilisateur créé.");
                return "redirect:/users";
            } catch (IllegalArgumentException e) {
                result.rejectValue("email", "duplicate", e.getMessage());
            }
        }
        model.addAttribute("roles", Role.values());
        return "users/form";
    }
}
