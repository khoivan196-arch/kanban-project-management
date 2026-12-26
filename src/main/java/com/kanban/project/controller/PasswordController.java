package com.kanban.project.controller;

import com.kanban.project.service.PasswordService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
public class PasswordController {

    private final PasswordService passwordService;

    public PasswordController(PasswordService passwordService) {
        this.passwordService = passwordService;
    }

    @PutMapping("/api/admin/users/{userId}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@PathVariable("userId") Long userId,
                              @RequestBody Map<String, String> body) {
        passwordService.resetPassword(userId, body.get("newPassword"), body.get("confirmPassword"));
    }

    @PutMapping("/api/auth/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeOwnPassword(@RequestBody Map<String, String> body, Authentication authentication,
                                  HttpServletRequest request, HttpServletResponse response) {
        passwordService.changeOwnPassword(body.get("currentPassword"), body.get("newPassword"), body.get("confirmPassword"));
        new SecurityContextLogoutHandler().logout(request, response, authentication);
    }
}
