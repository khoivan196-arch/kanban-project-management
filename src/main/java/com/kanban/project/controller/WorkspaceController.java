package com.kanban.project.controller;

import com.kanban.project.dto.WorkspaceRequest;
import com.kanban.project.dto.WorkspaceResponse;
import com.kanban.project.service.WorkspaceService;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

import java.util.List;

@RestController
@RequestMapping("/api/workspaces")
public class WorkspaceController {

    private final WorkspaceService workspaceService;

    public WorkspaceController(
            WorkspaceService workspaceService) {

        this.workspaceService = workspaceService;
    }

    @GetMapping
    public List<WorkspaceResponse> getAll(
            @RequestParam(required = false) String keyword) {

        return workspaceService.search(keyword);
    }

    @GetMapping("/{workspaceId}")
    public WorkspaceResponse getById(
            @PathVariable Long workspaceId) {

        return workspaceService.getById(workspaceId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WorkspaceResponse create(
            @Valid @RequestBody WorkspaceRequest request) {

        return workspaceService.create(request);
    }

    @PutMapping("/{workspaceId}")
    public WorkspaceResponse update(
            @PathVariable Long workspaceId,
            @Valid @RequestBody WorkspaceRequest request) {

        return workspaceService.update(workspaceId, request);
    }

    @DeleteMapping("/{workspaceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable Long workspaceId) {

        workspaceService.delete(workspaceId);
    }

    @GetMapping("/deleted")
    public List<WorkspaceResponse> getDeletedWorkspaces() {

        return workspaceService.getDeletedWorkspaces();
    }

    @PatchMapping("/{workspaceId}/restore")
    public WorkspaceResponse restore(
            @PathVariable Long workspaceId) {

        return workspaceService.restore(workspaceId);
    }
}