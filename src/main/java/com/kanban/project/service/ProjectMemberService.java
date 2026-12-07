package com.kanban.project.service;

import com.kanban.project.entity.ProjectEntity;
import com.kanban.project.entity.ProjectMemberEntity;
import com.kanban.project.entity.UserEntity;
import com.kanban.project.entity.WorkspaceMemberEntity;

import com.kanban.project.repository.ProjectMemberRepository;
import com.kanban.project.repository.WorkspaceMemberRepository;
import com.kanban.project.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class ProjectMemberService {

    private final ProjectMemberRepository memberRepository;

    private final WorkspaceMemberRepository workspaceMemberRepository;

    private final UserRepository userRepository;

    private final ProjectService projectService;

    private final NotificationService notificationService;

    private static final Set<String> VALID_ROLES = Set.of(
        "OWNER_PM",
        "TEAM_LEAD",
        "MEMBER",
        "VIEWER"
    );

    public ProjectMemberService(
        ProjectMemberRepository memberRepository,
        WorkspaceMemberRepository workspaceMemberRepository,
        UserRepository userRepository,
        ProjectService projectService,
        NotificationService notificationService
    ) {

        this.memberRepository = memberRepository;

        this.workspaceMemberRepository = workspaceMemberRepository;

        this.userRepository = userRepository;

        this.projectService = projectService;

        this.notificationService = notificationService;
    }

    // =========================
    // CHUYỂN ĐỔI RESPONSE
    // =========================

    private Map<String, Object> toResponse(
        ProjectMemberEntity member
    ) {

        UserEntity user = member.getUser();

        Map<String, Object> response =
            new LinkedHashMap<>();

        response.put(
            "projectMemberId",
            member.getProjectMemberId()
        );

        response.put(
            "userId",
            user.getUserId()
        );

        response.put(
            "username",
            user.getUsername()
        );

        response.put(
            "fullName",
            user.getFullName()
        );

        response.put(
            "email",
            user.getEmail()
        );

        response.put(
            "jobPosition",
            user.getJobPosition()
        );

        response.put(
            "avatarUrl",
            user.getAvatarUrl()
        );

        response.put(
            "active",
            user.getActive()
        );

        response.put(
            "projectRole",
            member.getProjectRole()
        );

        response.put(
            "joinedAt",
            member.getJoinedAt()
        );

        return response;
    }

    // =========================
    // LẤY DANH SÁCH THÀNH VIÊN
    // =========================

    public List<Map<String, Object>> getMembers(
        Long projectId
    ) {

        projectService.requireProjectDetails(projectId);

        return memberRepository

            .findMembersWithUser(projectId)

            .stream()

            .map(this::toResponse)

            .toList();
    }

    // =========================
    // LẤY NGƯỜI DÙNG CÓ THỂ THÊM
    // =========================

    public List<Map<String, Object>> getAvailableUsers(
        Long projectId
    ) {

        ProjectEntity project =
            projectService.requireProjectManage(projectId);

        Long workspaceId =
            project.getWorkspace().getWorkspaceId();

        return workspaceMemberRepository

            .findMembersWithUser(workspaceId)

            .stream()

            .map(WorkspaceMemberEntity::getUser)

            .filter(user ->
                Boolean.TRUE.equals(user.getActive())
            )

            .filter(user ->
                "USER".equals(user.getSystemRole())
            )

            .filter(user ->
                !memberRepository
                    .existsByProject_ProjectIdAndUser_UserId(
                        projectId,
                        user.getUserId()
                    )
            )

            .map(user -> {

                Map<String, Object> response =
                    new LinkedHashMap<>();

                response.put(
                    "userId",
                    user.getUserId()
                );

                response.put(
                    "fullName",
                    user.getFullName()
                );

                response.put(
                    "email",
                    user.getEmail()
                );

                response.put(
                    "jobPosition",
                    user.getJobPosition()
                );

                return response;
            })

            .toList();
    }

    // =========================
    // CHUẨN HÓA VAI TRÒ
    // =========================

    private String normalizeRole(String role) {

        String value = role == null

            ? ""

            : role.trim().toUpperCase(Locale.ROOT);

        if (!VALID_ROLES.contains(value)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Vai trò dự án không hợp lệ"
            );
        }

        return value;
    }

    // =========================
    // TÊN HIỂN THỊ VAI TRÒ
    // =========================

    private String getRoleDisplayName(String role) {

        return switch (role) {

            case "OWNER_PM" -> "Project Owner / PM";

            case "TEAM_LEAD" -> "Team Lead";

            case "MEMBER" -> "Member";

            case "VIEWER" -> "Viewer";

            default -> role;
        };
    }

    // =========================
    // KIỂM TRA NGƯỜI DÙNG
    // =========================

    private void validateUser(
        ProjectEntity project,
        UserEntity user
    ) {

        if (!Boolean.TRUE.equals(user.getActive())) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Tài khoản chưa được kích hoạt"
            );
        }

        if (!"USER".equals(user.getSystemRole())) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "ADMIN không cần tham gia với vai trò thành viên"
            );
        }

        boolean workspaceMember =

            workspaceMemberRepository

                .existsByWorkspace_WorkspaceIdAndUser_UserId(
                    project.getWorkspace().getWorkspaceId(),
                    user.getUserId()
                );

        if (!workspaceMember) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Người dùng chưa thuộc Workspace"
            );
        }
    }

    // =========================
    // KIỂM TRA VAI TRÒ DỰ ÁN
    // =========================

    private void validateRole(
        ProjectEntity project,
        UserEntity user,
        String role
    ) {

        // Chỉ ADMIN được bổ nhiệm OWNER_PM

        if ("OWNER_PM".equals(role)) {

            projectService.requireAdmin();

            if (!"PM".equalsIgnoreCase(
                    user.getJobPosition()
                )) {

                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Chỉ nhân sự có chức vụ PM được làm OWNER_PM"
                );
            }
        }

        // CLIENT chỉ được cấp quyền VIEWER

        if ("CLIENT".equalsIgnoreCase(
                user.getJobPosition()
            )

                && !"VIEWER".equals(role)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "CLIENT chỉ được cấp vai trò VIEWER"
            );
        }

        // Mỗi dự án chỉ có một PM và một Team Lead

        if ("OWNER_PM".equals(role)

                || "TEAM_LEAD".equals(role)) {

            boolean exists =

                memberRepository

                    .existsByProject_ProjectIdAndProjectRole(
                        project.getProjectId(),
                        role
                    );

            if (exists) {

                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Dự án đã có thành viên giữ vai trò " + role
                );
            }
        }

        // Không cấp VIEWER nếu còn công việc được giao

        if ("VIEWER".equals(role)

                && memberRepository.countAssignedIssues(
                    project.getProjectId(),
                    user.getUserId()
                ) > 0) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Hãy chuyển công việc được giao trước khi cấp quyền VIEWER"
            );
        }
    }

    // =========================
    // TÌM THÀNH VIÊN DỰ ÁN
    // =========================

    private ProjectMemberEntity findMember(
        Long projectId,
        Long userId
    ) {

        return memberRepository

            .findByProject_ProjectIdAndUser_UserId(
                projectId,
                userId
            )

            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Không tìm thấy thành viên dự án"
            ));
    }

    // =========================
    // KIỂM TRA THAY ĐỔI PM VÀ LEAD
    // =========================

    private void validateLeaderRemoval(
        ProjectEntity project,
        ProjectMemberEntity member
    ) {

        String role =
            member.getProjectRole();

        if ("OWNER_PM".equals(role)) {

            projectService.requireAdmin();
        }

        if ("IN_PROGRESS".equals(project.getStatus())

                && (

                    "OWNER_PM".equals(role)

                    || "TEAM_LEAD".equals(role)

                )) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Hãy chuyển dự án sang ON_HOLD trước khi thay đổi PM hoặc Team Lead"
            );
        }
    }

    // =========================
    // KIỂM TRA NGƯỜI NHẬN THÔNG BÁO
    // =========================

    private boolean canReceiveNotification(
        UserEntity recipient,
        UserEntity actor
    ) {

        if (recipient == null

                || recipient.getUserId() == null

                || actor == null

                || actor.getUserId() == null

                || !Boolean.TRUE.equals(
                    recipient.getActive()
                )) {

            return false;
        }

        return !Objects.equals(
            recipient.getUserId(),
            actor.getUserId()
        );
    }

    // =========================
    // THÔNG BÁO THÊM THÀNH VIÊN
    // =========================

    private void notifyMemberAdded(
        ProjectEntity project,
        UserEntity recipient,
        String role,
        UserEntity actor
    ) {

        if (!canReceiveNotification(
                recipient,
                actor
            )) {

            return;
        }

        String content =

            actor.getFullName()

            + " đã thêm bạn vào dự án "

            + project.getName()

            + " ("

            + project.getProjectKey()

            + ") với vai trò "

            + getRoleDisplayName(role)

            + ".";

        notificationService.createNotification(
            recipient,
            null,
            "PROJECT_MEMBER_ADDED",
            content,
            actor.getUserId()
        );
    }

    // =========================
    // THÔNG BÁO THAY ĐỔI VAI TRÒ
    // =========================

    private void notifyRoleChanged(
        ProjectEntity project,
        UserEntity recipient,
        String oldRole,
        String newRole,
        UserEntity actor
    ) {

        if (Objects.equals(
                oldRole,
                newRole
            )) {

            return;
        }

        if (!canReceiveNotification(
                recipient,
                actor
            )) {

            return;
        }

        String content;

        if ("OWNER_PM".equals(newRole)) {

            content =

                actor.getFullName()

                + " đã bổ nhiệm bạn làm Project Owner / PM"

                + " của dự án "

                + project.getName()

                + ".";

        } else if ("TEAM_LEAD".equals(newRole)) {

            content =

                actor.getFullName()

                + " đã bổ nhiệm bạn làm Team Lead"

                + " của dự án "

                + project.getName()

                + ".";

        } else {

            content =

                actor.getFullName()

                + " đã thay đổi vai trò của bạn trong dự án "

                + project.getName()

                + " từ "

                + getRoleDisplayName(oldRole)

                + " thành "

                + getRoleDisplayName(newRole)

                + ".";
        }

        notificationService.createNotification(
            recipient,
            null,
            "PROJECT_ROLE_CHANGED",
            content,
            actor.getUserId()
        );
    }

    // =========================
    // THÊM THÀNH VIÊN VÀO DỰ ÁN
    // =========================

    @Transactional
    public Map<String, Object> addMember(
        Long projectId,
        Long userId,
        String requestedRole
    ) {

        ProjectEntity project =
            projectService.requireProjectManage(projectId);

        UserEntity currentUser =
            projectService.getCurrentUser();

        String role =
            normalizeRole(requestedRole);

        UserEntity user =

            userRepository

                .findById(userId)

                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Không tìm thấy người dùng"
                ));

        validateUser(
            project,
            user
        );

        // Kiểm tra thành viên đã tồn tại

        if (memberRepository

                .existsByProject_ProjectIdAndUser_UserId(
                    projectId,
                    userId
                )) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Người dùng đã tham gia dự án"
            );
        }

        validateRole(
            project,
            user,
            role
        );

        ProjectMemberEntity member =
            new ProjectMemberEntity();

        member.setProject(project);

        member.setUser(user);

        member.setProjectRole(role);

        // Lưu thành viên dự án

        memberRepository.saveAndFlush(member);

        // Tạo thông báo cho thành viên mới

        notifyMemberAdded(
            project,
            user,
            role,
            currentUser
        );

        return toResponse(member);
    }

    // =========================
    // CẬP NHẬT VAI TRÒ THÀNH VIÊN
    // =========================

    @Transactional
    public Map<String, Object> updateRole(
        Long projectId,
        Long userId,
        String requestedRole
    ) {

        ProjectEntity project =
            projectService.requireProjectManage(projectId);

        ProjectMemberEntity member =
            findMember(projectId, userId);

        UserEntity currentUser =
            projectService.getCurrentUser();

        String role =
            normalizeRole(requestedRole);

        String oldRole =
            member.getProjectRole();

        // Chỉ ADMIN được thay đổi OWNER_PM

        if ("OWNER_PM".equals(oldRole)

                || "OWNER_PM".equals(role)) {

            projectService.requireAdmin();
        }

        // Không thay đổi thì không tạo thông báo

        if (role.equals(oldRole)) {

            return toResponse(member);
        }

        validateLeaderRemoval(
            project,
            member
        );

        validateUser(
            project,
            member.getUser()
        );

        validateRole(
            project,
            member.getUser(),
            role
        );

        member.setProjectRole(role);

        // Lưu vai trò mới

        memberRepository.saveAndFlush(member);

        // Tạo thông báo thay đổi vai trò

        notifyRoleChanged(
            project,
            member.getUser(),
            oldRole,
            role,
            currentUser
        );

        return toResponse(member);
    }

    // =========================
    // XÓA THÀNH VIÊN KHỎI DỰ ÁN
    // =========================

    @Transactional
    public void removeMember(
        Long projectId,
        Long userId
    ) {

        ProjectEntity project =
            projectService.requireProjectManage(projectId);

        ProjectMemberEntity member =
            findMember(projectId, userId);

        validateLeaderRemoval(
            project,
            member
        );

        long assignedIssues =

            memberRepository.countAssignedIssues(
                projectId,
                userId
            );

        if (assignedIssues > 0) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Thành viên còn công việc được giao hoặc cần review"
            );
        }

        memberRepository.delete(member);

        memberRepository.flush();
    }
}