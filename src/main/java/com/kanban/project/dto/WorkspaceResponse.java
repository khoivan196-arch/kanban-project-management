package com.kanban.project.dto;

import java.time.LocalDateTime;

public class WorkspaceResponse {

    private Long workspaceId;

    private String name;

    private String description;

    private LocalDateTime createdAt;

    private LocalDateTime deletedAt;

    private long memberCount;

    private boolean active;

    public WorkspaceResponse() {
    }

    public WorkspaceResponse(
            Long workspaceId,
            String name,
            String description,
            LocalDateTime createdAt,
            LocalDateTime deletedAt,
            long memberCount,
            boolean active) {

        this.workspaceId = workspaceId;
        this.name = name;
        this.description = description;
        this.createdAt = createdAt;
        this.deletedAt = deletedAt;
        this.memberCount = memberCount;
        this.active = active;
    }

    public Long getWorkspaceId() {
        return workspaceId;
    }

    public void setWorkspaceId(Long workspaceId) {
        this.workspaceId = workspaceId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(LocalDateTime deletedAt) {
        this.deletedAt = deletedAt;
    }

    public long getMemberCount() {
        return memberCount;
    }

    public void setMemberCount(long memberCount) {
        this.memberCount = memberCount;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}