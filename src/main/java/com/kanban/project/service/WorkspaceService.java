package com.kanban.project.service;

import com.kanban.project.dto.WorkspaceRequest;
import com.kanban.project.dto.WorkspaceResponse;
import com.kanban.project.entity.UserEntity;
import com.kanban.project.entity.WorkspaceEntity;
import com.kanban.project.repository.ProjectRepository;
import com.kanban.project.repository.WorkspaceRepository;
import com.kanban.project.repository.WorkspaceMemberRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class WorkspaceService {

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final UserService userService;
    private final ProjectRepository projectRepository;

    public WorkspaceService(
            WorkspaceRepository workspaceRepository,
            WorkspaceMemberRepository workspaceMemberRepository,
            UserService userService,
            ProjectRepository projectRepository) {

        this.workspaceRepository = workspaceRepository;
        this.workspaceMemberRepository = workspaceMemberRepository;
        this.userService = userService;
        this.projectRepository = projectRepository;
    }

    // Lấy người dùng đang đăng nhập
    public UserEntity getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Bạn chưa đăng nhập");
        }

        String email = authentication.getName();

        UserEntity user = userService.byEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Không tìm thấy người dùng"));

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Tài khoản đã bị vô hiệu hóa");
        }

        return user;
    }

    // Kiểm tra quyền ADMIN
    public boolean isAdmin(UserEntity user) {
        return "ADMIN".equals(user.getSystemRole());
    }

    public void requireAdmin() {

        if (!isAdmin(getCurrentUser())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Bạn không có quyền thực hiện chức năng này");
        }
    }

    // Tìm Workspace theo ID
    private WorkspaceEntity findWorkspace(Long workspaceId) {

        return workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy Workspace"));
    }

    // Tìm Workspace đang hoạt động
    public WorkspaceEntity findActiveWorkspace(Long workspaceId) {

        return workspaceRepository
                .findByWorkspaceIdAndDeletedAtIsNull(workspaceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Workspace không tồn tại hoặc đã bị xóa"));
    }

    // Kiểm tra quyền truy cập Workspace
    public WorkspaceEntity requireWorkspaceRead(Long workspaceId) {

        UserEntity user = getCurrentUser();

        WorkspaceEntity workspace =
                findActiveWorkspace(workspaceId);

        if (!isAdmin(user)) {

            boolean isMember = workspaceMemberRepository
                    .existsByWorkspace_WorkspaceIdAndUser_UserId(
                            workspaceId,
                            user.getUserId());

            if (!isMember) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Bạn không thuộc Workspace này");
            }
        }

        return workspace;
    }

    // Chuyển Entity sang DTO
    private WorkspaceResponse toResponse(WorkspaceEntity workspace) {

        long memberCount = workspaceMemberRepository
                .countByWorkspace_WorkspaceId(
                        workspace.getWorkspaceId());

        return new WorkspaceResponse(
                workspace.getWorkspaceId(),
                workspace.getName(),
                workspace.getDescription(),
                workspace.getCreatedAt(),
                workspace.getDeletedAt(),
                memberCount,
                workspace.getDeletedAt() == null
        );
    }

    // Lấy danh sách Workspace theo quyền
    public List<WorkspaceResponse> getAll() {

        UserEntity user = getCurrentUser();

        List<WorkspaceEntity> workspaces;

        if (isAdmin(user)) {

            workspaces = workspaceRepository
                    .findByDeletedAtIsNullOrderByCreatedAtDesc();

        } else {

            workspaces = workspaceRepository
                    .findActiveWorkspacesByUserId(
                            user.getUserId());
        }

        return workspaces.stream()
                .map(this::toResponse)
                .toList();
    }

    // Xem chi tiết Workspace
    public WorkspaceResponse getById(Long workspaceId) {

        WorkspaceEntity workspace =
                requireWorkspaceRead(workspaceId);

        return toResponse(workspace);
    }

    // Tìm kiếm Workspace
    public List<WorkspaceResponse> search(String keyword) {

        if (keyword == null || keyword.isBlank()) {
            return getAll();
        }

        UserEntity user = getCurrentUser();

        keyword = keyword.trim();

        List<WorkspaceEntity> workspaces;

        if (isAdmin(user)) {

            workspaces = workspaceRepository
                    .findByNameContainingIgnoreCaseAndDeletedAtIsNull(
                            keyword);

        } else {

            workspaces = workspaceRepository
                    .searchWorkspacesByUserId(
                            user.getUserId(),
                            keyword);
        }

        return workspaces.stream()
                .map(this::toResponse)
                .toList();
    }

    // Tạo Workspace
    @Transactional
    public WorkspaceResponse create(WorkspaceRequest request) {

        requireAdmin();

        String name = request.getName().trim();

        if (workspaceRepository
                .existsByNameIgnoreCaseAndDeletedAtIsNull(name)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Tên Workspace đã tồn tại");
        }

        WorkspaceEntity workspace = new WorkspaceEntity();

        workspace.setName(name);
        workspace.setDescription(request.getDescription());

        WorkspaceEntity saved =
                workspaceRepository.save(workspace);

        return toResponse(saved);
    }

    // Cập nhật Workspace
    @Transactional
    public WorkspaceResponse update(
            Long workspaceId,
            WorkspaceRequest request) {

        requireAdmin();

        WorkspaceEntity workspace =
                findActiveWorkspace(workspaceId);

        String name = request.getName().trim();

        boolean exists = workspaceRepository
                .existsByNameIgnoreCaseAndDeletedAtIsNullAndWorkspaceIdNot(
                        name,
                        workspaceId);

        if (exists) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Tên Workspace đã tồn tại");
        }

        workspace.setName(name);
        workspace.setDescription(request.getDescription());

        WorkspaceEntity updated =
                workspaceRepository.save(workspace);

        return toResponse(updated);
    }

    // Xóa mềm Workspace
    @Transactional
    public void delete(Long workspaceId) {

        requireAdmin();

        WorkspaceEntity workspace =
                findActiveWorkspace(workspaceId);

        // Chỉ xóa Workspace khi không còn Project đang hiển thị (chưa bị xóa mềm).
        if (!projectRepository
                .findByWorkspace_WorkspaceIdAndDeletedAtIsNullAndWorkspace_DeletedAtIsNullOrderByCreatedAtDesc(workspaceId)
                .isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Không thể xóa Workspace vì vẫn còn dự án. Hãy xử lý các dự án trước.");
        }

        workspace.setDeletedAt(LocalDateTime.now());

        workspaceRepository.save(workspace);
    }

    // Lấy danh sách Workspace đã xóa
    public List<WorkspaceResponse> getDeletedWorkspaces() {

        requireAdmin();

        return workspaceRepository
                .findByDeletedAtIsNotNullOrderByDeletedAtDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Khôi phục Workspace
    @Transactional
    public WorkspaceResponse restore(Long workspaceId) {

        requireAdmin();

        WorkspaceEntity workspace =
                findWorkspace(workspaceId);

        if (workspace.getDeletedAt() == null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Workspace đang hoạt động");
        }

        if (workspaceRepository
                .existsByNameIgnoreCaseAndDeletedAtIsNull(
                        workspace.getName())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Không thể khôi phục vì tên Workspace đã tồn tại");
        }

        workspace.setDeletedAt(null);

        WorkspaceEntity restored =
                workspaceRepository.save(workspace);

        return toResponse(restored);
    }
}