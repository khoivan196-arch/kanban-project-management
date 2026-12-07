package com.kanban.project.controller;

import com.kanban.project.service.KanbanService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/kanban")
public class KanbanController {

    private final KanbanService kanbanService;

    public KanbanController(
        KanbanService kanbanService
    ) {
        this.kanbanService = kanbanService;
    }

    @GetMapping("/projects")
    public List<Map<String, Object>> getProjects() {

        return kanbanService.getProjects();
    }

    @GetMapping("/{projectId}")
    public Map<String, Object> getBoard(

        @PathVariable("projectId")
        Long projectId

    ) {

        return kanbanService.getBoard(projectId);
    }

    @GetMapping("/{projectId}/assignable-users")
    public List<Map<String, Object>> getAssignableUsers(

        @PathVariable("projectId")
        Long projectId

    ) {

        return kanbanService.getAssignableUsers(
            projectId
        );
    }

    @PatchMapping("/{projectId}/columns/{columnId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void renameColumn(

        @PathVariable("projectId")
        Long projectId,

        @PathVariable("columnId")
        Long columnId,

        @RequestBody
        Map<String, String> request

    ) {

        kanbanService.renameColumn(
            projectId,
            columnId,
            request.get("name")
        );
    }
}