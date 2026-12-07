package com.kanban.project.controller;

import com.kanban.project.dto.RegisterRequest;
import com.kanban.project.service.RegisterService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class RegisterController {

    private final RegisterService registerService;

    public RegisterController(
            RegisterService registerService) {

        this.registerService = registerService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> register(

            @Valid
            @RequestBody RegisterRequest request) {

        registerService.register(request);

        return Map.of(
            "message",
            "Đăng ký thành công. Vui lòng chờ ADMIN kích hoạt tài khoản."
        );
    }
}