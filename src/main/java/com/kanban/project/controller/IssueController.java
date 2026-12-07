package com.kanban.project.controller;

import com.kanban.project.dto.IssueRequest;
import com.kanban.project.service.IssueService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/projects/{projectId}/issues")
public class IssueController {

    private final IssueService issueService;

    public IssueController(
        IssueService issueService
    ) {
        this.issueService = issueService;
    }

    @GetMapping("/{issueId}")
    public Map<String, Object> getById(

        @PathVariable("projectId")
        Long projectId,

        @PathVariable("issueId")
        Long issueId

    ) {

        return issueService.getById(
            projectId,
            issueId
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> create(

        @PathVariable("projectId")
        Long projectId,

        @Valid
        @RequestBody
        IssueRequest request

    ) {

        return issueService.create(
            projectId,
            request
        );
    }

    @PutMapping("/{issueId}")
    public Map<String, Object> update(

        @PathVariable("projectId")
        Long projectId,

        @PathVariable("issueId")
        Long issueId,

        @Valid
        @RequestBody
        IssueRequest request

    ) {

        return issueService.update(
            projectId,
            issueId,
            request
        );
    }

    @PatchMapping("/{issueId}/move")
    public Map<String, Object> move(

        @PathVariable("projectId")
        Long projectId,

        @PathVariable("issueId")
        Long issueId,

        @RequestBody
        Map<String, Long> request

    ) {

        Long columnId = request.get("columnId");

        Long position = request.get("position");

        if (columnId == null
                || columnId <= 0
                || (position != null
                    && (position < 0
                        || position > Integer.MAX_VALUE))) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Vị trí công việc không hợp lệ"
            );
        }

        return issueService.move(
            projectId,
            issueId,
            columnId,
            position == null
                ? null
                : position.intValue()
        );
    }

    @DeleteMapping("/{issueId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(

        @PathVariable("projectId")
        Long projectId,

        @PathVariable("issueId")
        Long issueId

    ) {

        issueService.delete(
            projectId,
            issueId
        );
    }
}