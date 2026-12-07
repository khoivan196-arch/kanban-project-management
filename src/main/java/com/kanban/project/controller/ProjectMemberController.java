package com.kanban.project.controller;

import com.kanban.project.service.ProjectMemberService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects/{projectId}/members")
public class ProjectMemberController {

    private final ProjectMemberService memberService;

    public ProjectMemberController(
        ProjectMemberService memberService
    ) {
        this.memberService = memberService;
    }

    @GetMapping
    public List<Map<String, Object>> getMembers(

        @PathVariable("projectId")
        Long projectId

    ) {

        return memberService.getMembers(projectId);
    }

    @GetMapping("/available")
    public List<Map<String, Object>> getAvailableUsers(

        @PathVariable("projectId")
        Long projectId

    ) {

        return memberService.getAvailableUsers(projectId);
    }

    @PostMapping("/{userId}")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> addMember(

        @PathVariable("projectId")
        Long projectId,

        @PathVariable("userId")
        Long userId,

        @RequestBody
        Map<String, String> request

    ) {

        return memberService.addMember(
            projectId,
            userId,
            request.get("projectRole")
        );
    }

    @PatchMapping("/{userId}/role")
    public Map<String, Object> updateRole(

        @PathVariable("projectId")
        Long projectId,

        @PathVariable("userId")
        Long userId,

        @RequestBody
        Map<String, String> request

    ) {

        return memberService.updateRole(
            projectId,
            userId,
            request.get("projectRole")
        );
    }

    @DeleteMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(

        @PathVariable("projectId")
        Long projectId,

        @PathVariable("userId")
        Long userId

    ) {

        memberService.removeMember(
            projectId,
            userId
        );
    }
}