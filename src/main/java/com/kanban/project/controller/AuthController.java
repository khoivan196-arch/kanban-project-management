package com.kanban.project.controller;

import com.kanban.project.entity.UserEntity;
import com.kanban.project.service.UserService;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/csrf")
    public CsrfToken csrf(CsrfToken csrfToken) {
        return csrfToken;
    }

    @GetMapping("/me")
    public Map<String, Object> me(
            Authentication authentication) {

        UserEntity user = userService
                .byEmail(authentication.getName())
                .orElseThrow(() ->
                    new IllegalStateException(
                        "Khong tim thay tai khoan"));

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("userId", user.getUserId());
        result.put("username", user.getUsername());
        result.put("email", user.getEmail());
        result.put("fullName", user.getFullName());
        result.put("systemRole", user.getSystemRole());
        result.put("jobPosition", user.getJobPosition());
        result.put("avatarUrl", user.getAvatarUrl());
        result.put("active", user.getActive());

        return result;
    }
}