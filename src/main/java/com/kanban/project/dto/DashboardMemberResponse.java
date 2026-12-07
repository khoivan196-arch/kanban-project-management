package com.kanban.project.dto;

public record DashboardMemberResponse(
    Long userId,
    String fullName,
    String projectRole,
    long total,
    long todo,
    long inProgress,
    long review,
    long done,
    long overdue,
    double completionRate
) {
}