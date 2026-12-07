package com.kanban.project.controller;

import com.kanban.project.service.IssueAttachmentService;

import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(
    "/api/projects/{projectId}/issues/{issueId}/attachments"
)
public class IssueAttachmentController {

    private final IssueAttachmentService attachmentService;

    public IssueAttachmentController(
        IssueAttachmentService attachmentService
    ) {
        this.attachmentService = attachmentService;
    }

    @GetMapping
    public List<Map<String, Object>> getAttachments(

        @PathVariable("projectId") Long projectId,

        @PathVariable("issueId") Long issueId

    ) {

        return attachmentService.getAttachments(
            projectId,
            issueId
        );
    }

    @PostMapping(
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> upload(

        @PathVariable("projectId") Long projectId,

        @PathVariable("issueId") Long issueId,

        @RequestParam("file") MultipartFile file

    ) {

        return attachmentService.upload(
            projectId,
            issueId,
            file
        );
    }

    @GetMapping("/{attachmentId}/download")
    public ResponseEntity<Resource> download(

        @PathVariable("projectId") Long projectId,

        @PathVariable("issueId") Long issueId,

        @PathVariable("attachmentId") Long attachmentId

    ) {

        return attachmentService.download(
            projectId,
            issueId,
            attachmentId
        );
    }

    @DeleteMapping("/{attachmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(

        @PathVariable("projectId") Long projectId,

        @PathVariable("issueId") Long issueId,

        @PathVariable("attachmentId") Long attachmentId

    ) {

        attachmentService.delete(
            projectId,
            issueId,
            attachmentId
        );
    }
}