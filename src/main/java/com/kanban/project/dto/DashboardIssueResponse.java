package com.kanban.project.dto;

import java.time.LocalDate;

public record DashboardIssueResponse(
    Long issueId,
    String issueKey,
    String title,
    String issueType,
    String priority,
    String columnName,
    String statusCategory,
    Long assigneeId,
    String assigneeName,
    LocalDate dueDate,
    long overdueDays
) {
}