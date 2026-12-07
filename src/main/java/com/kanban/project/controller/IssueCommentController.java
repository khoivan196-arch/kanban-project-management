package com.kanban.project.controller;

import com.kanban.project.service.IssueCommentService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(
    "/api/projects/{projectId}/issues/{issueId}/comments"
)
public class IssueCommentController {

    private final IssueCommentService commentService;

    public IssueCommentController(
        IssueCommentService commentService
    ) {
        this.commentService = commentService;
    }

    @GetMapping
    public List<Map<String, Object>> getComments(

        @PathVariable("projectId") Long projectId,

        @PathVariable("issueId") Long issueId

    ) {

        return commentService.getComments(
            projectId,
            issueId
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> create(

        @PathVariable("projectId") Long projectId,

        @PathVariable("issueId") Long issueId,

        @RequestBody Map<String, String> request

    ) {

        return commentService.create(
            projectId,
            issueId,
            request.get("content")
        );
    }

    @PutMapping("/{commentId}")
    public Map<String, Object> update(

        @PathVariable("projectId") Long projectId,

        @PathVariable("issueId") Long issueId,

        @PathVariable("commentId") Long commentId,

        @RequestBody Map<String, String> request

    ) {

        return commentService.update(
            projectId,
            issueId,
            commentId,
            request.get("content")
        );
    }

    @DeleteMapping("/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(

        @PathVariable("projectId") Long projectId,

        @PathVariable("issueId") Long issueId,

        @PathVariable("commentId") Long commentId

    ) {

        commentService.delete(
            projectId,
            issueId,
            commentId
        );
    }
}