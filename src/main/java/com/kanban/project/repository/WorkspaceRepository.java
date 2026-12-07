package com.kanban.project.repository;

import com.kanban.project.entity.WorkspaceEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WorkspaceRepository
        extends JpaRepository<WorkspaceEntity, Long> {

    List<WorkspaceEntity> findByDeletedAtIsNullOrderByCreatedAtDesc();

    List<WorkspaceEntity> findByDeletedAtIsNotNullOrderByDeletedAtDesc();

    Optional<WorkspaceEntity> findByWorkspaceIdAndDeletedAtIsNull(
            Long workspaceId);

    List<WorkspaceEntity> findByNameContainingIgnoreCaseAndDeletedAtIsNull(
            String name);

    boolean existsByNameIgnoreCaseAndDeletedAtIsNull(
            String name);

    boolean existsByNameIgnoreCaseAndDeletedAtIsNullAndWorkspaceIdNot(
            String name, Long workspaceId);

    @Query("""
        SELECT w
        FROM WorkspaceEntity w
        JOIN WorkspaceMemberEntity wm
            ON wm.workspace = w
        WHERE wm.user.userId = :userId
          AND w.deletedAt IS NULL
        ORDER BY w.createdAt DESC
        """)
    List<WorkspaceEntity> findActiveWorkspacesByUserId(
            @Param("userId") Long userId);

    @Query("""
        SELECT w
        FROM WorkspaceEntity w
        JOIN WorkspaceMemberEntity wm
            ON wm.workspace = w
        WHERE wm.user.userId = :userId
          AND w.deletedAt IS NULL
          AND LOWER(w.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
        ORDER BY w.createdAt DESC
        """)
    List<WorkspaceEntity> searchWorkspacesByUserId(
            @Param("userId") Long userId,
            @Param("keyword") String keyword);
}