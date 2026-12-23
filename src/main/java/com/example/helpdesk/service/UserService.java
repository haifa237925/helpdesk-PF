package com.example.helpdesk.service;

import com.example.helpdesk.domain.AppUser;
import com.example.helpdesk.domain.Role;
import com.example.helpdesk.dto.UserForm;

import java.util.List;

public interface UserService {
    List<AppUser> findAll();
    List<AppUser> findByRole(Role role);
    AppUser create(UserForm form);
}
