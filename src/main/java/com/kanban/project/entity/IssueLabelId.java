package com.kanban.project.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class IssueLabelId implements Serializable {

    private static final long serialVersionUID = 1L;

    @Column(name = "issue_id")
    private Long issueId;

    @Column(name = "label_id")
    private Long labelId;

    public IssueLabelId() {
    }

    public IssueLabelId(Long issueId, Long labelId) {
        this.issueId = issueId;
        this.labelId = labelId;
    }

    public Long getIssueId() {
        return issueId;
    }

    public void setIssueId(Long issueId) {
        this.issueId = issueId;
    }

    public Long getLabelId() {
        return labelId;
    }

    public void setLabelId(Long labelId) {
        this.labelId = labelId;
    }

    @Override
    public boolean equals(Object object) {

        if (this == object) {
            return true;
        }

        if (!(object instanceof IssueLabelId)) {
            return false;
        }

        IssueLabelId other = (IssueLabelId) object;

        return Objects.equals(issueId, other.issueId)
            && Objects.equals(labelId, other.labelId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(issueId, labelId);
    }
}