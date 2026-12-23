package com.example.helpdesk.security;

import com.example.helpdesk.domain.AppUser;
import com.example.helpdesk.domain.Role;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/** Utilisateur connecté : on garde l'id et le rôle pour appliquer les règles d'accès. */
public class AppUserDetails implements UserDetails {

    private final Long id;
    private final String email;
    private final String fullName;
    private final String password;
    private final Role role;

    public AppUserDetails(AppUser user) {
        this.id = user.getId();
        this.email = user.getEmail();
        this.fullName = user.getFullName();
        this.password = user.getPassword();
        this.role = user.getRole();
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public Role getRole() { return role; }

    public boolean isAdmin() { return role == Role.ADMIN; }
    public boolean isAgent() { return role == Role.AGENT; }
    public boolean isClient() { return role == Role.CLIENT; }
    /** Agent ou administrateur. */
    public boolean isStaff() { return role != Role.CLIENT; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override public String getPassword() { return password; }
    @Override public String getUsername() { return email; }
}
