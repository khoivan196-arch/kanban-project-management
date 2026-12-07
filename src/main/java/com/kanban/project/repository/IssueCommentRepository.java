package com.kanban.project.repository;

import com.kanban.project.entity.IssueCommentEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IssueCommentRepository
        extends JpaRepository<IssueCommentEntity, Long> {

    List<IssueCommentEntity>
        findByIssue_IssueIdOrderByCreatedAtAsc(
            Long issueId
        );

    Optional<IssueCommentEntity>
        findByCommentIdAndIssue_IssueId(
            Long commentId,
            Long issueId
        );

    long countByIssue_IssueId(Long issueId);
}