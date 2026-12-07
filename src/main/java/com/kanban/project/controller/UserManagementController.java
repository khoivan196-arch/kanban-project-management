package com.kanban.project.controller;

import com.kanban.project.dto.UserResponse;
import com.kanban.project.dto.UserUpdateRequest;
import com.kanban.project.service.UserManagementService;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
public class UserManagementController {

    private final UserManagementService userManagementService;

    public UserManagementController(
            UserManagementService userManagementService) {

        this.userManagementService = userManagementService;
    }

    @GetMapping
    public List<UserResponse> getAll(

            @RequestParam(
                name = "keyword",
                required = false
            ) String keyword,

            @RequestParam(
                name = "jobPosition",
                required = false
            ) String jobPosition,

            @RequestParam(
                name = "active",
                required = false
            ) Boolean active) {

        return userManagementService.search(
            keyword,
            jobPosition,
            active
        );
    }

    @GetMapping("/{userId}")
    public UserResponse getById(

            @PathVariable("userId") Long userId) {

        return userManagementService.getById(userId);
    }

    @PutMapping("/{userId}")
    public UserResponse update(

            @PathVariable("userId") Long userId,

            @Valid
            @RequestBody UserUpdateRequest request) {

        return userManagementService.update(
            userId,
            request
        );
    }

    @PatchMapping("/{userId}/activate")
    public UserResponse activate(

            @PathVariable("userId") Long userId) {

        return userManagementService.activate(userId);
    }

    @PatchMapping("/{userId}/deactivate")
    public UserResponse deactivate(

            @PathVariable("userId") Long userId) {

        return userManagementService.deactivate(userId);
    }
}