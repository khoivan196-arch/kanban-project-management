package com.kanban.project.service;

import com.kanban.project.entity.UserEntity;
import com.kanban.project.entity.WorkspaceEntity;
import com.kanban.project.entity.WorkspaceMemberEntity;
import com.kanban.project.repository.UserRepository;
import com.kanban.project.repository.WorkspaceMemberRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

@Service
@Transactional(readOnly = true)
public class WorkspaceMemberService {

    private final WorkspaceMemberRepository memberRepository;
    private final WorkspaceService workspaceService;
    private final UserRepository userRepository;

    public WorkspaceMemberService(
            WorkspaceMemberRepository memberRepository,
            WorkspaceService workspaceService,
            UserRepository userRepository) {

        this.memberRepository = memberRepository;
        this.workspaceService = workspaceService;
        this.userRepository = userRepository;
    }

    private Map<String, Object> toResponse(
            WorkspaceMemberEntity member) {

        UserEntity user = member.getUser();

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("workspaceMemberId",
                member.getWorkspaceMemberId());
        response.put("userId", user.getUserId());
        response.put("username", user.getUsername());
        response.put("fullName", user.getFullName());
        response.put("email", user.getEmail());
        response.put("jobPosition", user.getJobPosition());
        response.put("avatarUrl", user.getAvatarUrl());
        response.put("active", user.getActive());
        response.put("joinedAt", member.getJoinedAt());

        return response;
    }

    public List<Map<String, Object>> getMembers(
            Long workspaceId) {

        workspaceService.requireWorkspaceRead(workspaceId);

        return memberRepository.findMembersWithUser(workspaceId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public List<Map<String, Object>> getAvailableUsers(
            Long workspaceId) {

        workspaceService.requireAdmin();
        workspaceService.findActiveWorkspace(workspaceId);

        return userRepository.findByActive(true)
                .stream()
                .filter(user -> "USER".equals(user.getSystemRole()))
                .filter(user -> !memberRepository
                        .existsByWorkspace_WorkspaceIdAndUser_UserId(
                                workspaceId,
                                user.getUserId()))
                .map(user -> {

                    Map<String, Object> result =
                            new LinkedHashMap<>();

                    result.put("userId", user.getUserId());
                    result.put("fullName", user.getFullName());
                    result.put("email", user.getEmail());
                    result.put("jobPosition", user.getJobPosition());

                    return result;
                })
                .toList();
    }

    @Transactional
    public Map<String, Object> addMember(
            Long workspaceId, Long userId) {

        workspaceService.requireAdmin();

        WorkspaceEntity workspace =
                workspaceService.findActiveWorkspace(workspaceId);

        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy người dùng"));

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tài khoản chưa được kích hoạt");
        }

        if (!"USER".equals(user.getSystemRole())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "ADMIN không cần tham gia Workspace");
        }

        if (memberRepository
                .existsByWorkspace_WorkspaceIdAndUser_UserId(
                        workspaceId, userId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Người dùng đã thuộc Workspace");
        }

        WorkspaceMemberEntity member =
                new WorkspaceMemberEntity();

        member.setWorkspace(workspace);
        member.setUser(user);

        return toResponse(memberRepository.save(member));
    }

    @Transactional
    public void removeMember(
            Long workspaceId, Long userId) {

        workspaceService.requireAdmin();
        workspaceService.findActiveWorkspace(workspaceId);

        WorkspaceMemberEntity member = memberRepository
                .findByWorkspace_WorkspaceIdAndUser_UserId(
                        workspaceId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy thành viên"));

        if (memberRepository.countProjectMemberships(
                workspaceId, userId) > 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Thành viên vẫn đang thuộc dự án trong Workspace");
        }

        memberRepository.delete(member);
        memberRepository.flush();
    }
}