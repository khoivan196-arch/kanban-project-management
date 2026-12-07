package com.kanban.project.security;

import com.kanban.project.entity.UserEntity;
import com.kanban.project.service.UserService;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class DatabaseUserDetailsService
        implements UserDetailsService {

    private final UserService userService;

    public DatabaseUserDetailsService(UserService userService) {
        this.userService = userService;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {

        if (email == null || email.isBlank()) {
            throw new UsernameNotFoundException(
                    "Gmail khong hop le");
        }

        email = email.trim().toLowerCase(Locale.ROOT);

        if (!email.matches("^[^\\s@]+@gmail\\.com$")) {
            throw new UsernameNotFoundException(
                    "Vui long su dung Gmail");
        }

        UserEntity user = userService.byEmail(email)
                .orElseThrow(() ->
                    new UsernameNotFoundException(
                        "Khong tim thay tai khoan"));

        return User.builder()
                .username(user.getEmail())
                .password(user.getPasswordHash())
                .roles(user.getSystemRole())
                .disabled(!Boolean.TRUE.equals(user.getActive()))
                .build();
    }
}