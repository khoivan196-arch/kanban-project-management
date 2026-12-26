package com.kanban.project.service;

import com.kanban.project.dto.ProjectRequest;
import com.kanban.project.dto.ProjectResponse;

import com.kanban.project.entity.IssueEntity;
import com.kanban.project.entity.ProjectEntity;
import com.kanban.project.entity.ProjectMemberEntity;
import com.kanban.project.entity.UserEntity;
import com.kanban.project.entity.WorkspaceEntity;

import com.kanban.project.repository.IssueRepository;
import com.kanban.project.repository.ProjectRepository;
import com.kanban.project.repository.ProjectMemberRepository;

import jakarta.persistence.EntityManager;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class ProjectService {

    private final ProjectRepository projectRepository;

    private final ProjectMemberRepository memberRepository;

    private final WorkspaceService workspaceService;

    private final EntityManager entityManager;
    private final IssueRepository issueRepository;

    private static final Set<String> VALID_STATUS = Set.of(
        "PLANNING",
        "IN_PROGRESS",
        "ON_HOLD",
        "COMPLETED",
        "CANCELLED"
    );

    public ProjectService(
        ProjectRepository projectRepository,
        ProjectMemberRepository memberRepository,
        WorkspaceService workspaceService,
        EntityManager entityManager,
        IssueRepository issueRepository
    ) {
        this.projectRepository = projectRepository;
        this.memberRepository = memberRepository;
        this.workspaceService = workspaceService;
        this.entityManager = entityManager;
        this.issueRepository = issueRepository;
    }

    public UserEntity getCurrentUser() {
        return workspaceService.getCurrentUser();
    }

    public boolean isAdmin(UserEntity user) {
        return "ADMIN".equals(user.getSystemRole());
    }

    public boolean isClient(UserEntity user) {
        return !isAdmin(user)
            && "CLIENT".equalsIgnoreCase(user.getJobPosition());
    }

    public void requireAdmin() {

        if (!isAdmin(getCurrentUser())) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Chỉ ADMIN được thực hiện chức năng này"
            );
        }
    }

    public void requireStaff() {

        if (isClient(getCurrentUser())) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "CLIENT không có quyền quản lý dự án"
            );
        }
    }

    public ProjectEntity findActiveProject(Long projectId) {

        return projectRepository
            .findByProjectIdAndDeletedAtIsNullAndWorkspace_DeletedAtIsNull(
                projectId
            )
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Không tìm thấy dự án"
            ));
    }

    public String getProjectRole(Long projectId) {

        UserEntity user = getCurrentUser();

        if (isAdmin(user)) {
            return "ADMIN";
        }

        return memberRepository
            .findUserRole(projectId, user.getUserId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Bạn không phải thành viên dự án"
            ));
    }

    public ProjectEntity requireProjectRead(Long projectId) {

        ProjectEntity project = findActiveProject(projectId);

        getProjectRole(projectId);

        return project;
    }

    public ProjectEntity requireProjectManage(Long projectId) {

        requireStaff();

        ProjectEntity project = requireProjectRead(projectId);

        String role = getProjectRole(projectId);

        if (!"ADMIN".equals(role)
                && !"OWNER_PM".equals(role)) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Bạn không có quyền quản lý dự án"
            );
        }

        return project;
    }

    public ProjectEntity requireProjectDetails(Long projectId) {

        requireStaff();

        ProjectEntity project = requireProjectRead(projectId);

        if ("VIEWER".equals(getProjectRole(projectId))) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "VIEWER chỉ được xem Kanban Board và Dashboard"
            );
        }

        return project;
    }

    private ProjectResponse toResponse(
        ProjectEntity project,
        UserEntity user
    ) {

        ProjectResponse response = new ProjectResponse();

        Long projectId = project.getProjectId();

        response.setProjectId(projectId);

        response.setWorkspaceId(
            project.getWorkspace().getWorkspaceId()
        );

        response.setWorkspaceName(
            project.getWorkspace().getName()
        );

        response.setProjectKey(project.getProjectKey());

        response.setName(project.getName());

        response.setDescription(project.getDescription());

        response.setStatus(project.getStatus());

        response.setStartDate(project.getStartDate());

        response.setEndDate(project.getEndDate());

        response.setCreatedAt(project.getCreatedAt());

        response.setDeletedAt(project.getDeletedAt());

        response.setActive(project.getDeletedAt() == null);

        response.setMemberCount(
            memberRepository.countByProject_ProjectId(projectId)
        );

        response.setOwnerName(
            memberRepository
                .findByProject_ProjectIdAndProjectRole(
                    projectId,
                    "OWNER_PM"
                )
                .map(ProjectMemberEntity::getUser)
                .map(UserEntity::getFullName)
                .orElse(null)
        );

        response.setTeamLeadName(
            memberRepository
                .findByProject_ProjectIdAndProjectRole(
                    projectId,
                    "TEAM_LEAD"
                )
                .map(ProjectMemberEntity::getUser)
                .map(UserEntity::getFullName)
                .orElse(null)
        );

        response.setCurrentRole(
            isAdmin(user)
                ? "ADMIN"
                : memberRepository
                    .findUserRole(projectId, user.getUserId())
                    .orElse("VIEWER")
        );

        return response;
    }

    public List<ProjectResponse> getAll(
        Long workspaceId,
        String keyword,
        String status
    ) {

        requireStaff();

        UserEntity user = getCurrentUser();

        List<ProjectEntity> projects;

        if (isAdmin(user)) {

            projects = projectRepository
                .findByDeletedAtIsNullAndWorkspace_DeletedAtIsNullOrderByCreatedAtDesc();

        } else {

            projects = projectRepository
                .findActiveProjectsByUserId(user.getUserId());
        }

        String search = keyword == null
            ? ""
            : keyword.trim().toLowerCase(Locale.ROOT);

        String filterStatus = status == null
            ? ""
            : status.trim().toUpperCase(Locale.ROOT);

        return projects.stream()

            .filter(project ->
                workspaceId == null
                || workspaceId.equals(
                    project.getWorkspace().getWorkspaceId()
                )
            )

            .filter(project ->
                search.isEmpty()
                || project.getName()
                    .toLowerCase(Locale.ROOT)
                    .contains(search)
                || project.getProjectKey()
                    .toLowerCase(Locale.ROOT)
                    .contains(search)
            )

            .filter(project ->
                filterStatus.isEmpty()
                || filterStatus.equals(project.getStatus())
            )

            .map(project -> toResponse(project, user))

            .filter(response ->
                !"VIEWER".equals(response.getCurrentRole())
            )

            .toList();
    }

    public ProjectResponse getById(Long projectId) {

        ProjectEntity project =
            requireProjectDetails(projectId);

        return toResponse(project, getCurrentUser());
    }

    private void validateDates(ProjectRequest request) {

        if (request.getStartDate() != null
                && request.getEndDate() != null
                && request.getEndDate()
                    .isBefore(request.getStartDate())) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Ngày kết thúc không được trước ngày bắt đầu"
            );
        }
    }

    private String normalizeStatus(String status) {

        String value = status == null
            ? "PLANNING"
            : status.trim().toUpperCase(Locale.ROOT);

        if (!VALID_STATUS.contains(value)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Trạng thái dự án không hợp lệ"
            );
        }

        return value;
    }

    private void validateProjectLeaders(
        Long projectId,
        String status
    ) {

        if (!"IN_PROGRESS".equals(status)) {
            return;
        }

        long owners = memberRepository
            .countByProject_ProjectIdAndProjectRole(
                projectId,
                "OWNER_PM"
            );

        long leads = memberRepository
            .countByProject_ProjectIdAndProjectRole(
                projectId,
                "TEAM_LEAD"
            );

        if (owners != 1 || leads != 1) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Dự án phải có một PM và một Team Lead trước khi bắt đầu"
            );
        }
    }

    @Transactional
    public ProjectResponse create(ProjectRequest request) {

        requireAdmin();

        validateDates(request);

        WorkspaceEntity workspace =
            workspaceService.findActiveWorkspace(
                request.getWorkspaceId()
            );

        String projectKey = request.getProjectKey()
            .trim()
            .toUpperCase(Locale.ROOT);

        if (projectRepository
                .existsByProjectKeyIgnoreCase(projectKey)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Mã dự án đã tồn tại"
            );
        }

        if (!"PLANNING".equals(
                normalizeStatus(request.getStatus()))) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Dự án mới phải ở trạng thái PLANNING"
            );
        }

        ProjectEntity project = new ProjectEntity();

        project.setWorkspace(workspace);

        project.setProjectKey(projectKey);

        project.setName(request.getName().trim());

        project.setDescription(request.getDescription());

        project.setStatus("PLANNING");

        project.setStartDate(request.getStartDate());

        project.setEndDate(request.getEndDate());

        projectRepository.saveAndFlush(project);

        initializeBoard(project.getProjectId());

        return toResponse(project, getCurrentUser());
    }

    private void initializeBoard(Long projectId) {

        entityManager.createNativeQuery("""
            INSERT INTO board_columns
                (project_id, name, position, status_category)
            VALUES
                (:projectId, 'TO DO', 0, 'TODO'),
                (:projectId, 'IN PROGRESS', 1, 'IN_PROGRESS'),
                (:projectId, 'REVIEW', 2, 'REVIEW'),
                (:projectId, 'DONE', 3, 'DONE')
            """)
            .setParameter("projectId", projectId)
            .executeUpdate();
    }

    @Transactional
    public ProjectResponse update(
        Long projectId,
        ProjectRequest request
    ) {

        ProjectEntity project =
            requireProjectManage(projectId);

        validateDates(request);

        if (!project.getWorkspace().getWorkspaceId()
                .equals(request.getWorkspaceId())) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Không được thay đổi Workspace của dự án"
            );
        }

        if (!project.getProjectKey()
                .equalsIgnoreCase(request.getProjectKey().trim())) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Không được thay đổi mã dự án"
            );
        }

        String status =
            normalizeStatus(request.getStatus());

        validateProjectLeaders(projectId, status);

        // Chỉ xác nhận hoàn thành khi dự án có công việc và tất cả đã Done.
        if ("COMPLETED".equals(status) && !"COMPLETED".equals(project.getStatus())) {
            List<IssueEntity> tasks = issueRepository
                .findByProject_ProjectIdOrderByPositionAscIssueIdAsc(projectId);

            if (tasks.isEmpty()) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Không thể hoàn thành dự án chưa có công việc."
                );
            }

            if (tasks.stream().anyMatch(task -> !"DONE".equals(task.getColumn().getStatusCategory()))) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Không thể hoàn thành dự án vì vẫn còn công việc chưa Done."
                );
            }
        }

        project.setName(request.getName().trim());

        project.setDescription(request.getDescription());

        project.setStatus(status);

        project.setStartDate(request.getStartDate());

        project.setEndDate(request.getEndDate());

        projectRepository.saveAndFlush(project);

        return toResponse(project, getCurrentUser());
    }

    @Transactional
    public void delete(Long projectId) {

        requireAdmin();

        ProjectEntity project =
            findActiveProject(projectId);

        // Không cho xóa dự án đang thực hiện hoặc đang tạm dừng.
        String status = project.getStatus();
        if ("IN_PROGRESS".equals(status) || "ON_HOLD".equals(status)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Không thể xóa dự án đang thực hiện hoặc đang tạm dừng."
            );
        }

        // PLANNING, COMPLETED và CANCELLED được xóa mềm, không phụ thuộc Task.

        project.setDeletedAt(LocalDateTime.now());

        projectRepository.save(project);
    }

    public List<ProjectResponse> getDeletedProjects() {

        requireAdmin();

        UserEntity user = getCurrentUser();

        return projectRepository
            .findByDeletedAtIsNotNullAndWorkspace_DeletedAtIsNullOrderByDeletedAtDesc()
            .stream()
            .map(project -> toResponse(project, user))
            .toList();
    }

    @Transactional
    public ProjectResponse restore(Long projectId) {

        requireAdmin();

        ProjectEntity project = projectRepository
            .findById(projectId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Không tìm thấy dự án"
            ));

        if (project.getDeletedAt() == null) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Dự án chưa bị xóa"
            );
        }

        workspaceService.findActiveWorkspace(
            project.getWorkspace().getWorkspaceId()
        );

        validateProjectLeaders(
            projectId,
            project.getStatus()
        );

        project.setDeletedAt(null);

        projectRepository.saveAndFlush(project);

        return toResponse(project, getCurrentUser());
    }
}