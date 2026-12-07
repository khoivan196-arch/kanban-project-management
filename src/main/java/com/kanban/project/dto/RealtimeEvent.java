package com.kanban.project.dto;

import java.time.LocalDateTime;

public class RealtimeEvent {

    private String eventType;

    private Long projectId;

    private Long issueId;

    private Long actorId;

    private LocalDateTime timestamp;

    public RealtimeEvent() {
    }

    public RealtimeEvent(
            String eventType,
            Long projectId,
            Long issueId,
            Long actorId) {

        this.eventType = eventType;
        this.projectId = projectId;
        this.issueId = issueId;
        this.actorId = actorId;
        this.timestamp = LocalDateTime.now();
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public Long getIssueId() {
        return issueId;
    }

    public void setIssueId(Long issueId) {
        this.issueId = issueId;
    }

    public Long getActorId() {
        return actorId;
    }

    public void setActorId(Long actorId) {
        this.actorId = actorId;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}