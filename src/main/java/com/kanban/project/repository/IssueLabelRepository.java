package com.kanban.project.repository;

import com.kanban.project.entity.IssueLabelEntity;
import com.kanban.project.entity.IssueLabelId;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IssueLabelRepository
        extends JpaRepository<IssueLabelEntity, IssueLabelId> {

    List<IssueLabelEntity>
        findByIssue_IssueId(Long issueId);

    List<IssueLabelEntity>
        findByLabel_LabelId(Long labelId);

    List<IssueLabelEntity>
        findByIssue_Project_ProjectId(Long projectId);

    boolean existsByIssue_IssueIdAndLabel_LabelId(
        Long issueId,
        Long labelId
    );

    void deleteByIssue_IssueIdAndLabel_LabelId(
        Long issueId,
        Long labelId
    );

    void deleteByLabel_LabelId(Long labelId);
}