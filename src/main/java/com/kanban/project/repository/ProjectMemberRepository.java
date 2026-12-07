package com.kanban.project.repository;

import com.kanban.project.entity.ProjectMemberEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectMemberRepository
        extends JpaRepository<ProjectMemberEntity, Long> {

    List<ProjectMemberEntity> findByProject_ProjectId(
        Long projectId
    );

    List<ProjectMemberEntity> findByUser_UserId(
        Long userId
    );

    Optional<ProjectMemberEntity>
        findByProject_ProjectIdAndUser_UserId(
            Long projectId,
            Long userId
        );

    Optional<ProjectMemberEntity>
        findByProject_ProjectIdAndProjectRole(
            Long projectId,
            String projectRole
        );

    boolean existsByProject_ProjectIdAndUser_UserId(
        Long projectId,
        Long userId
    );

    boolean existsByProject_ProjectIdAndProjectRole(
        Long projectId,
        String projectRole
    );

    long countByProject_ProjectId(
        Long projectId
    );

    long countByProject_ProjectIdAndProjectRole(
        Long projectId,
        String projectRole
    );

    @Query("""
        SELECT pm
        FROM ProjectMemberEntity pm
        JOIN FETCH pm.user
        WHERE pm.project.projectId = :projectId
        ORDER BY pm.joinedAt ASC
        """)
    List<ProjectMemberEntity> findMembersWithUser(
        @Param("projectId") Long projectId
    );

    @Query("""
        SELECT pm.projectRole
        FROM ProjectMemberEntity pm
        WHERE pm.project.projectId = :projectId
        AND pm.user.userId = :userId
        """)
    Optional<String> findUserRole(
        @Param("projectId") Long projectId,
        @Param("userId") Long userId
    );

    @Query(
        value = """
            SELECT COUNT(*)
            FROM issues
            WHERE project_id = :projectId
            AND (
                assignee_id = :userId
                OR reviewer_id = :userId
            )
            """,
        nativeQuery = true
    )
    long countAssignedIssues(
        @Param("projectId") Long projectId,
        @Param("userId") Long userId
    );
}