package com.kanban.project.repository;

import com.kanban.project.entity.IssueEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IssueRepository
        extends JpaRepository<IssueEntity, Long> {

    List<IssueEntity>
        findByProject_ProjectIdOrderByPositionAscIssueIdAsc(
            Long projectId
        );

    List<IssueEntity>
        findByColumn_ColumnIdOrderByPositionAscIssueIdAsc(
            Long columnId
        );

    Optional<IssueEntity>
        findByIssueIdAndProject_ProjectId(
            Long issueId,
            Long projectId
        );

    boolean existsByIssueKey(String issueKey);

    long countByProject_ProjectId(Long projectId);

    @Query("""
        SELECT COALESCE(MAX(i.position), -1)
        FROM IssueEntity i
        WHERE i.column.columnId = :columnId
        """)
    Integer findMaxPosition(
        @Param("columnId") Long columnId
    );

    List<IssueEntity>
        findByAssignee_UserIdAndProject_DeletedAtIsNullAndProject_Workspace_DeletedAtIsNull(
            Long userId
        );

    @Query("""
        SELECT i
        FROM IssueEntity i
        JOIN FETCH i.column
        LEFT JOIN FETCH i.assignee
        WHERE i.project.projectId = :projectId
        ORDER BY i.issueId ASC
        """)
    List<IssueEntity> findDashboardIssues(
        @Param("projectId") Long projectId
    );
}