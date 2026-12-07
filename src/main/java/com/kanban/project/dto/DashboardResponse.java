package com.kanban.project.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record DashboardResponse(
    Long projectId,
    String projectKey,
    String projectName,
    String workspaceName,
    String projectStatus,
    String currentRole,

    LocalDate startDate,
    LocalDate endDate,

    long totalIssues,
    long todoIssues,
    long inProgressIssues,
    long reviewIssues,
    long doneIssues,
    long overdueIssues,
    long upcomingIssues,
    long unassignedIssues,
    long totalMembers,

    double completionRate,

    Map<String, Long> statusStatistics,
    Map<String, Long> priorityStatistics,

    List<DashboardMemberResponse> memberStatistics,
    List<DashboardIssueResponse> overdueList,
    List<DashboardIssueResponse> upcomingList
) {
}