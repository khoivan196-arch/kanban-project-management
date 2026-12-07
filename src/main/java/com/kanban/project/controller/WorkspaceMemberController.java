package com.kanban.project.controller;

import com.kanban.project.service.WorkspaceMemberService;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/members")
public class WorkspaceMemberController {

    private final WorkspaceMemberService memberService;

    public WorkspaceMemberController(
            WorkspaceMemberService memberService) {

        this.memberService = memberService;
    }

    @GetMapping
    public List<Map<String, Object>> getMembers(
            @PathVariable("workspaceId") Long workspaceId) {

        return memberService.getMembers(workspaceId);
    }

    @GetMapping("/available")
    public List<Map<String, Object>> getAvailableUsers(
            @PathVariable("workspaceId") Long workspaceId) {

        return memberService.getAvailableUsers(workspaceId);
    }

    @PostMapping("/{userId}")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> addMember(
            @PathVariable("workspaceId") Long workspaceId,
            @PathVariable("userId") Long userId) {

        return memberService.addMember(workspaceId, userId);
    }

    @DeleteMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(
            @PathVariable("workspaceId") Long workspaceId,
            @PathVariable("userId") Long userId) {

        memberService.removeMember(workspaceId, userId);
    }
}