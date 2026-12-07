package com.kanban.project.repository;

import com.kanban.project.entity.ProjectEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectRepository
        extends JpaRepository<ProjectEntity, Long> {

    // Lấy tất cả dự án đang hoạt động

    List<ProjectEntity>
        findByDeletedAtIsNullAndWorkspace_DeletedAtIsNullOrderByCreatedAtDesc();

    // Lấy tất cả dự án đã xóa

    List<ProjectEntity>
        findByDeletedAtIsNotNullAndWorkspace_DeletedAtIsNullOrderByDeletedAtDesc();

    // Tìm dự án đang hoạt động theo ID

    Optional<ProjectEntity>
        findByProjectIdAndDeletedAtIsNullAndWorkspace_DeletedAtIsNull(
            Long projectId
        );

    // Tìm dự án theo mã dự án

    Optional<ProjectEntity> findByProjectKeyIgnoreCase(
        String projectKey
    );

    // Kiểm tra mã dự án đã tồn tại

    boolean existsByProjectKeyIgnoreCase(
        String projectKey
    );

    // Kiểm tra mã dự án khi cập nhật

    boolean existsByProjectKeyIgnoreCaseAndProjectIdNot(
        String projectKey,
        Long projectId
    );

    // Lấy danh sách dự án thuộc Workspace

    List<ProjectEntity>
        findByWorkspace_WorkspaceIdAndDeletedAtIsNullAndWorkspace_DeletedAtIsNullOrderByCreatedAtDesc(
            Long workspaceId
        );

    // Lọc dự án theo trạng thái

    List<ProjectEntity>
        findByStatusAndDeletedAtIsNullAndWorkspace_DeletedAtIsNullOrderByCreatedAtDesc(
            String status
        );

    // Đếm số dự án đang hoạt động trong Workspace

    long countByWorkspace_WorkspaceIdAndDeletedAtIsNullAndWorkspace_DeletedAtIsNull(
        Long workspaceId
    );

    // ADMIN tìm kiếm dự án theo tên hoặc mã

    @Query("""
        SELECT p
        FROM ProjectEntity p
        WHERE p.deletedAt IS NULL
        AND p.workspace.deletedAt IS NULL
        AND (
            LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
            OR
            LOWER(p.projectKey) LIKE LOWER(CONCAT('%', :keyword, '%'))
        )
        ORDER BY p.createdAt DESC
        """)
    List<ProjectEntity> searchActiveProjects(
        @Param("keyword") String keyword
    );

    // Lấy các dự án mà người dùng được tham gia

    @Query("""
        SELECT p
        FROM ProjectEntity p
        JOIN ProjectMemberEntity pm ON pm.project = p
        WHERE pm.user.userId = :userId
        AND p.deletedAt IS NULL
        AND p.workspace.deletedAt IS NULL
        ORDER BY p.createdAt DESC
        """)
    List<ProjectEntity> findActiveProjectsByUserId(
        @Param("userId") Long userId
    );

    // Lấy dự án của người dùng trong một Workspace

    @Query("""
        SELECT p
        FROM ProjectEntity p
        JOIN ProjectMemberEntity pm ON pm.project = p
        WHERE pm.user.userId = :userId
        AND p.workspace.workspaceId = :workspaceId
        AND p.deletedAt IS NULL
        AND p.workspace.deletedAt IS NULL
        ORDER BY p.createdAt DESC
        """)
    List<ProjectEntity> findProjectsByUserIdAndWorkspaceId(
        @Param("userId") Long userId,
        @Param("workspaceId") Long workspaceId
    );

    // Người dùng tìm kiếm trong các dự án được tham gia

    @Query("""
        SELECT p
        FROM ProjectEntity p
        JOIN ProjectMemberEntity pm ON pm.project = p
        WHERE pm.user.userId = :userId
        AND p.deletedAt IS NULL
        AND p.workspace.deletedAt IS NULL
        AND (
            LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
            OR
            LOWER(p.projectKey) LIKE LOWER(CONCAT('%', :keyword, '%'))
        )
        ORDER BY p.createdAt DESC
        """)
    List<ProjectEntity> searchProjectsByUserId(
        @Param("userId") Long userId,
        @Param("keyword") String keyword
    );

    // Kiểm tra người dùng có tham gia dự án hay không

    @Query("""
        SELECT COUNT(pm)
        FROM ProjectMemberEntity pm
        WHERE pm.project.projectId = :projectId
        AND pm.user.userId = :userId
        AND pm.project.deletedAt IS NULL
        AND pm.project.workspace.deletedAt IS NULL
        """)
    long countProjectAccess(
        @Param("projectId") Long projectId,
        @Param("userId") Long userId
    );
}