package com.kanban.project.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "issue_labels")
public class IssueLabelEntity {

    @EmbeddedId
    private IssueLabelId id;

    @MapsId("issueId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "issue_id", nullable = false)
    private IssueEntity issue;

    @MapsId("labelId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "label_id", nullable = false)
    private LabelEntity label;

    public IssueLabelEntity() {
    }

    public IssueLabelEntity(
            IssueEntity issue,
            LabelEntity label) {

        this.issue = issue;
        this.label = label;

        this.id = new IssueLabelId(
            issue.getIssueId(),
            label.getLabelId()
        );
    }

    public IssueLabelId getId() {
        return id;
    }

    public void setId(IssueLabelId id) {
        this.id = id;
    }

    public IssueEntity getIssue() {
        return issue;
    }

    public void setIssue(IssueEntity issue) {
        this.issue = issue;
    }

    public LabelEntity getLabel() {
        return label;
    }

    public void setLabel(LabelEntity label) {
        this.label = label;
    }
}