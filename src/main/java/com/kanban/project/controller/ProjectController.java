package com.kanban.project.controller;

import com.kanban.project.dto.ProjectRequest;
import com.kanban.project.dto.ProjectResponse;
import com.kanban.project.service.ProjectService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(
        ProjectService projectService
    ) {
        this.projectService = projectService;
    }

    @GetMapping
    public List<ProjectResponse> getAll(

        @RequestParam(
            name = "workspaceId",
            required = false
        )
        Long workspaceId,

        @RequestParam(
            name = "keyword",
            required = false
        )
        String keyword,

        @RequestParam(
            name = "status",
            required = false
        )
        String status

    ) {

        return projectService.getAll(
            workspaceId,
            keyword,
            status
        );
    }

    @GetMapping("/{projectId}")
    public ProjectResponse getById(

        @PathVariable("projectId")
        Long projectId

    ) {

        return projectService.getById(projectId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectResponse create(

        @Valid
        @RequestBody
        ProjectRequest request

    ) {

        return projectService.create(request);
    }

    @PutMapping("/{projectId}")
    public ProjectResponse update(

        @PathVariable("projectId")
        Long projectId,

        @Valid
        @RequestBody
        ProjectRequest request

    ) {

        return projectService.update(
            projectId,
            request
        );
    }

    @DeleteMapping("/{projectId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(

        @PathVariable("projectId")
        Long projectId

    ) {

        projectService.delete(projectId);
    }

    @GetMapping("/deleted")
    public List<ProjectResponse> getDeletedProjects() {

        return projectService.getDeletedProjects();
    }

    @PatchMapping("/{projectId}/restore")
    public ProjectResponse restore(

        @PathVariable("projectId")
        Long projectId

    ) {

        return projectService.restore(projectId);
    }
}