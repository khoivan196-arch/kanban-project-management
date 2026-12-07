package com.kanban.project.repository;

import com.kanban.project.entity.IssueAttachmentEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IssueAttachmentRepository
        extends JpaRepository<IssueAttachmentEntity, Long> {

    List<IssueAttachmentEntity>
        findByIssue_IssueIdOrderByCreatedAtDesc(
            Long issueId
        );

    Optional<IssueAttachmentEntity>
        findByAttachmentIdAndIssue_IssueId(
            Long attachmentId,
            Long issueId
        );

    long countByIssue_IssueId(Long issueId);
}