package com.example.helpdesk.security;

import com.example.helpdesk.domain.AppUser;
import com.example.helpdesk.domain.Role;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TicketAccessPolicyTest {

    private final TicketAccessPolicy policy = new TicketAccessPolicy();

    private AppUserDetails user(Long id, Role role) {
        AppUser u = new AppUser("Test", "t@t.tn", role, "hash");
        u.setId(id);
        return new AppUserDetails(u);
    }

    @Test
    void clientCanSeeOwnTicket() {
        assertThatCode(() -> policy.check(user(1L, Role.CLIENT), 1L)).doesNotThrowAnyException();
    }

    @Test
    void clientCannotSeeSomeoneElsesTicket() {
        assertThatThrownBy(() -> policy.check(user(1L, Role.CLIENT), 2L)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void staffCanSeeAnyTicket() {
        assertThatCode(() -> policy.check(user(9L, Role.AGENT), 2L)).doesNotThrowAnyException();
        assertThatCode(() -> policy.check(user(10L, Role.ADMIN), 2L)).doesNotThrowAnyException();
    }
}
