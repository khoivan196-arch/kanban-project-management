package com.kanban.project.service;

import com.kanban.project.dto.DashboardResponse;
import com.kanban.project.dto.DashboardMemberResponse;
import com.kanban.project.dto.DashboardIssueResponse;

import com.kanban.project.entity.IssueEntity;
import com.kanban.project.entity.ProjectEntity;
import com.kanban.project.entity.ProjectMemberEntity;
import com.kanban.project.entity.UserEntity;

import com.kanban.project.repository.IssueRepository;
import com.kanban.project.repository.ProjectRepository;
import com.kanban.project.repository.ProjectMemberRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final IssueRepository issueRepository;

    private final ProjectRepository projectRepository;

    private final ProjectMemberRepository memberRepository;

    private final ProjectService projectService;

    private static final ZoneId ZONE_ID =
        ZoneId.of("Asia/Ho_Chi_Minh");

    public DashboardService(
        IssueRepository issueRepository,
        ProjectRepository projectRepository,
        ProjectMemberRepository memberRepository,
        ProjectService projectService
    ) {
        this.issueRepository = issueRepository;
        this.projectRepository = projectRepository;
        this.memberRepository = memberRepository;
        this.projectService = projectService;
    }

    public List<Map<String, Object>> getProjects() {

        UserEntity user = projectService.getCurrentUser();

        List<ProjectEntity> projects;

        if (projectService.isAdmin(user)) {

            projects = projectRepository
                .findByDeletedAtIsNullAndWorkspace_DeletedAtIsNullOrderByCreatedAtDesc();

        } else {

            projects = projectRepository
                .findActiveProjectsByUserId(
                    user.getUserId()
                );
        }

        List<Map<String, Object>> result =
            new ArrayList<>();

        for (ProjectEntity project : projects) {

            Map<String, Object> item =
                new LinkedHashMap<>();

            item.put(
                "projectId",
                project.getProjectId()
            );

            item.put(
                "projectKey",
                project.getProjectKey()
            );

            item.put(
                "projectName",
                project.getName()
            );

            item.put(
                "workspaceName",
                project.getWorkspace().getName()
            );

            item.put(
                "status",
                project.getStatus()
            );

            result.add(item);
        }

        return result;
    }

    private boolean isDone(IssueEntity issue) {

        return "DONE".equals(
            issue.getColumn().getStatusCategory()
        );
    }

    private boolean isOverdue(
        IssueEntity issue,
        LocalDate today
    ) {

        return issue.getDueDate() != null
            && issue.getDueDate().isBefore(today)
            && !isDone(issue);
    }

    private boolean isUpcoming(
        IssueEntity issue,
        LocalDate today
    ) {

        return issue.getDueDate() != null
            && !issue.getDueDate().isBefore(today)
            && !issue.getDueDate().isAfter(
                today.plusDays(7)
            )
            && !isDone(issue);
    }

    private double calculateCompletionRate(
        long done,
        long total
    ) {

        if (total == 0) {
            return 0.0;
        }

        return Math.round(
            done * 10000.0 / total
        ) / 100.0;
    }

    private Map<String, Long> initializeStatusStatistics() {

        Map<String, Long> statistics =
            new LinkedHashMap<>();

        statistics.put("TODO", 0L);
        statistics.put("IN_PROGRESS", 0L);
        statistics.put("REVIEW", 0L);
        statistics.put("DONE", 0L);

        return statistics;
    }

    private Map<String, Long> initializePriorityStatistics() {

        Map<String, Long> statistics =
            new LinkedHashMap<>();

        statistics.put("HIGHEST", 0L);
        statistics.put("HIGH", 0L);
        statistics.put("MEDIUM", 0L);
        statistics.put("LOW", 0L);
        statistics.put("LOWEST", 0L);

        return statistics;
    }

    private DashboardIssueResponse toIssueResponse(
        IssueEntity issue,
        LocalDate today
    ) {

        UserEntity assignee = issue.getAssignee();

        long overdueDays = 0;

        if (isOverdue(issue, today)) {

            overdueDays = ChronoUnit.DAYS.between(
                issue.getDueDate(),
                today
            );
        }

        return new DashboardIssueResponse(
            issue.getIssueId(),
            issue.getIssueKey(),
            issue.getTitle(),
            issue.getIssueType(),
            issue.getPriority(),
            issue.getColumn().getName(),
            issue.getColumn().getStatusCategory(),

            assignee == null
                ? null
                : assignee.getUserId(),

            assignee == null
                ? "Chưa phân công"
                : assignee.getFullName(),

            issue.getDueDate(),
            overdueDays
        );
    }

    private List<DashboardMemberResponse>
        buildMemberStatistics(
            List<ProjectMemberEntity> members,
            List<IssueEntity> issues,
            LocalDate today
        ) {

        Map<Long, List<IssueEntity>> assignedIssues =
            new LinkedHashMap<>();

        for (IssueEntity issue : issues) {

            if (issue.getAssignee() == null) {
                continue;
            }

            Long userId =
                issue.getAssignee().getUserId();

            assignedIssues
                .computeIfAbsent(
                    userId,
                    key -> new ArrayList<>()
                )
                .add(issue);
        }

        List<DashboardMemberResponse> result =
            new ArrayList<>();

        for (ProjectMemberEntity member : members) {

            if ("VIEWER".equals(
                    member.getProjectRole())) {

                continue;
            }

            UserEntity user = member.getUser();

            List<IssueEntity> userIssues =
                assignedIssues.getOrDefault(
                    user.getUserId(),
                    List.of()
                );

            long total = userIssues.size();

            long todo = 0;
            long inProgress = 0;
            long review = 0;
            long done = 0;
            long overdue = 0;

            for (IssueEntity issue : userIssues) {

                String status = issue
                    .getColumn()
                    .getStatusCategory();

                switch (status) {

                    case "TODO" -> todo++;

                    case "IN_PROGRESS" ->
                        inProgress++;

                    case "REVIEW" -> review++;

                    case "DONE" -> done++;

                    default -> {
                    }
                }

                if (isOverdue(issue, today)) {
                    overdue++;
                }
            }

            result.add(
                new DashboardMemberResponse(
                    user.getUserId(),
                    user.getFullName(),
                    member.getProjectRole(),
                    total,
                    todo,
                    inProgress,
                    review,
                    done,
                    overdue,
                    calculateCompletionRate(
                        done,
                        total
                    )
                )
            );
        }

        result.sort(
            Comparator.comparingLong(
                DashboardMemberResponse::total
            )
            .reversed()
            .thenComparing(
                DashboardMemberResponse::fullName
            )
        );

        return result;
    }

    public DashboardResponse getDashboard(
        Long projectId
    ) {

        ProjectEntity project =
            projectService.requireProjectRead(
                projectId
            );

        UserEntity currentUser =
            projectService.getCurrentUser();

        String currentRole =
            projectService.isClient(currentUser)
                ? "VIEWER"
                : projectService.getProjectRole(
                    projectId
                );

        LocalDate today =
            LocalDate.now(ZONE_ID);

        List<IssueEntity> issues =
            issueRepository.findDashboardIssues(
                projectId
            );

        List<ProjectMemberEntity> members =
            memberRepository.findMembersWithUser(
                projectId
            );

        Map<String, Long> statusStatistics =
            initializeStatusStatistics();

        Map<String, Long> priorityStatistics =
            initializePriorityStatistics();

        List<DashboardIssueResponse> overdueList =
            new ArrayList<>();

        List<DashboardIssueResponse> upcomingList =
            new ArrayList<>();

        long unassignedIssues = 0;

        for (IssueEntity issue : issues) {

            String status = issue
                .getColumn()
                .getStatusCategory();

            statusStatistics.merge(
                status,
                1L,
                Long::sum
            );

            priorityStatistics.merge(
                issue.getPriority(),
                1L,
                Long::sum
            );

            if (issue.getAssignee() == null) {
                unassignedIssues++;
            }

            if (isOverdue(issue, today)) {

                overdueList.add(
                    toIssueResponse(issue, today)
                );
            }

            if (isUpcoming(issue, today)) {

                upcomingList.add(
                    toIssueResponse(issue, today)
                );
            }
        }

        overdueList.sort(
            Comparator.comparing(
                DashboardIssueResponse::dueDate
            )
            .thenComparing(
                DashboardIssueResponse::issueId
            )
        );

        upcomingList.sort(
            Comparator.comparing(
                DashboardIssueResponse::dueDate
            )
            .thenComparing(
                DashboardIssueResponse::issueId
            )
        );

        long totalIssues = issues.size();

        long todoIssues =
            statusStatistics.get("TODO");

        long inProgressIssues =
            statusStatistics.get("IN_PROGRESS");

        long reviewIssues =
            statusStatistics.get("REVIEW");

        long doneIssues =
            statusStatistics.get("DONE");

        double completionRate =
            calculateCompletionRate(
                doneIssues,
                totalIssues
            );

        List<DashboardMemberResponse>
            memberStatistics =
                buildMemberStatistics(
                    members,
                    issues,
                    today
                );

        return new DashboardResponse(
            project.getProjectId(),
            project.getProjectKey(),
            project.getName(),
            project.getWorkspace().getName(),
            project.getStatus(),
            currentRole,

            project.getStartDate(),
            project.getEndDate(),

            totalIssues,
            todoIssues,
            inProgressIssues,
            reviewIssues,
            doneIssues,
            overdueList.size(),
            upcomingList.size(),
            unassignedIssues,
            members.size(),

            completionRate,

            statusStatistics,
            priorityStatistics,

            memberStatistics,
            overdueList,
            upcomingList
        );
    }
}