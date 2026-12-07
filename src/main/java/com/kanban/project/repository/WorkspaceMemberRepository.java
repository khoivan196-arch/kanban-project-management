package com.kanban.project.repository;

import com.kanban.project.entity.WorkspaceMemberEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WorkspaceMemberRepository
        extends JpaRepository<WorkspaceMemberEntity, Long> {

    List<WorkspaceMemberEntity> findByWorkspace_WorkspaceId(
            Long workspaceId);

    List<WorkspaceMemberEntity> findByUser_UserId(
            Long userId);

    Optional<WorkspaceMemberEntity>
        findByWorkspace_WorkspaceIdAndUser_UserId(
            Long workspaceId, Long userId);

    boolean existsByWorkspace_WorkspaceIdAndUser_UserId(
            Long workspaceId, Long userId);

    long countByWorkspace_WorkspaceId(
            Long workspaceId);

    @Query("""
        SELECT wm
        FROM WorkspaceMemberEntity wm
        JOIN FETCH wm.user
        WHERE wm.workspace.workspaceId = :workspaceId
        ORDER BY wm.joinedAt ASC
        """)
    List<WorkspaceMemberEntity> findMembersWithUser(
            @Param("workspaceId") Long workspaceId);

    @Query(value = """
        SELECT COUNT(*)
        FROM project_members pm
        JOIN projects p
            ON p.project_id = pm.project_id
        WHERE p.workspace_id = :workspaceId
          AND pm.user_id = :userId
        """, nativeQuery = true)
    long countProjectMemberships(
            @Param("workspaceId") Long workspaceId,
            @Param("userId") Long userId);
}