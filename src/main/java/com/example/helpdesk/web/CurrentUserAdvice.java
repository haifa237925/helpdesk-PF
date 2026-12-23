package com.example.helpdesk.web;

import com.example.helpdesk.security.AppUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Rend l'utilisateur connecté disponible dans toutes les vues (${currentUser}). */
@ControllerAdvice(basePackages = "com.example.helpdesk.web")
public class CurrentUserAdvice {

    @ModelAttribute("currentUser")
    public AppUserDetails currentUser(@AuthenticationPrincipal AppUserDetails me) {
        return me;
    }
}
