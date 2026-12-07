package com.kanban.project.controller;

import com.kanban.project.dto.LabelRequest;
import com.kanban.project.service.LabelService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects/{projectId}")
public class LabelController {

    private final LabelService labelService;

    public LabelController(
            LabelService labelService) {

        this.labelService = labelService;
    }

    @GetMapping("/labels")
    public List<Map<String, Object>> getLabels(

            @PathVariable("projectId") Long projectId) {

        return labelService.getLabels(projectId);
    }

    @GetMapping("/labels/{labelId}")
    public Map<String, Object> getLabel(

            @PathVariable("projectId") Long projectId,

            @PathVariable("labelId") Long labelId) {

        return labelService.getLabel(
            projectId,
            labelId
        );
    }

    @PostMapping("/labels")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createLabel(

            @PathVariable("projectId") Long projectId,

            @Valid @RequestBody LabelRequest request) {

        return labelService.createLabel(
            projectId,
            request
        );
    }

    @PutMapping("/labels/{labelId}")
    public Map<String, Object> updateLabel(

            @PathVariable("projectId") Long projectId,

            @PathVariable("labelId") Long labelId,

            @Valid @RequestBody LabelRequest request) {

        return labelService.updateLabel(
            projectId,
            labelId,
            request
        );
    }

    @DeleteMapping("/labels/{labelId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLabel(

            @PathVariable("projectId") Long projectId,

            @PathVariable("labelId") Long labelId) {

        labelService.deleteLabel(
            projectId,
            labelId
        );
    }

    @GetMapping("/issues/{issueId}/labels")
    public List<Map<String, Object>> getIssueLabels(

            @PathVariable("projectId") Long projectId,

            @PathVariable("issueId") Long issueId) {

        return labelService.getIssueLabels(
            projectId,
            issueId
        );
    }

    @PutMapping("/issues/{issueId}/labels/{labelId}")
    public List<Map<String, Object>> addLabelToIssue(

            @PathVariable("projectId") Long projectId,

            @PathVariable("issueId") Long issueId,

            @PathVariable("labelId") Long labelId) {

        return labelService.addLabelToIssue(
            projectId,
            issueId,
            labelId
        );
    }

    @DeleteMapping("/issues/{issueId}/labels/{labelId}")
    public List<Map<String, Object>> removeLabelFromIssue(

            @PathVariable("projectId") Long projectId,

            @PathVariable("issueId") Long issueId,

            @PathVariable("labelId") Long labelId) {

        return labelService.removeLabelFromIssue(
            projectId,
            issueId,
            labelId
        );
    }

    @GetMapping("/issue-labels")
    public Map<Long, List<Map<String, Object>>> getProjectIssueLabels(

            @PathVariable("projectId") Long projectId) {

        return labelService.getProjectIssueLabels(
            projectId
        );
    }
}