package com.kanban.project.service;

import com.kanban.project.dto.MyTaskResponse;
import com.kanban.project.entity.IssueEntity;
import com.kanban.project.entity.UserEntity;
import com.kanban.project.repository.IssueRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class MyTaskService {

    private final IssueRepository issueRepository;

    private final ProjectService projectService;

    private final KanbanService kanbanService;

    public MyTaskService(
            IssueRepository issueRepository,
            ProjectService projectService,
            KanbanService kanbanService
    ) {

        this.issueRepository = issueRepository;

        this.projectService = projectService;

        this.kanbanService = kanbanService;
    }

    // =========================
    // KIỂM TRA QUYỀN TRUY CẬP
    // =========================

    private UserEntity requireAccess() {

        UserEntity user =
            projectService.getCurrentUser();

        if ("ADMIN".equalsIgnoreCase(
                user.getSystemRole())) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Admin không sử dụng chức năng My Tasks"
            );
        }

        if ("CLIENT".equalsIgnoreCase(
                user.getJobPosition())) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Khách hàng không có quyền truy cập My Tasks"
            );
        }

        return user;
    }

    // =========================
    // KIỂM TRA QUYỀN DỰ ÁN
    // =========================

    private boolean canAccessProject(Long projectId) {

        try {

            projectService.requireProjectRead(
                projectId
            );

            String role =
                kanbanService.getEffectiveRole(
                    projectId
                );

            return List.of(
                "OWNER_PM",
                "TEAM_LEAD",
                "MEMBER"
            ).contains(role);

        } catch (ResponseStatusException exception) {

            if (exception.getStatusCode().value() == 403
                    || exception.getStatusCode().value() == 404) {

                return false;
            }

            throw exception;
        }
    }

    // =========================
    // KIỂM TRA DEADLINE
    // =========================

    private boolean isOverdue(IssueEntity issue) {

        if (issue.getDueDate() == null) {

            return false;
        }

        if ("DONE".equals(
                issue.getColumn().getStatusCategory())) {

            return false;
        }

        LocalDate today = LocalDate.now(
            ZoneId.of("Asia/Ho_Chi_Minh")
        );

        return issue.getDueDate().isBefore(today);
    }

    // =========================
    // CHUYỂN ENTITY SANG DTO
    // =========================

    private MyTaskResponse toResponse(
            IssueEntity issue
    ) {

        MyTaskResponse response =
            new MyTaskResponse();

        response.setIssueId(
            issue.getIssueId()
        );

        response.setIssueKey(
            issue.getIssueKey()
        );

        response.setTitle(
            issue.getTitle()
        );

        response.setDescription(
            issue.getDescription()
        );

        response.setProjectId(
            issue.getProject().getProjectId()
        );

        response.setProjectKey(
            issue.getProject().getProjectKey()
        );

        response.setProjectName(
            issue.getProject().getName()
        );

        response.setColumnId(
            issue.getColumn().getColumnId()
        );

        response.setColumnName(
            issue.getColumn().getName()
        );

        response.setStatusCategory(
            issue.getColumn().getStatusCategory()
        );

        response.setIssueType(
            issue.getIssueType()
        );

        response.setPriority(
            issue.getPriority()
        );

        if (issue.getAssignee() != null) {

            response.setAssigneeId(
                issue.getAssignee().getUserId()
            );

            response.setAssigneeName(
                issue.getAssignee().getFullName()
            );
        }

        response.setStartDate(
            issue.getStartDate()
        );

        response.setDueDate(
            issue.getDueDate()
        );

        response.setCreatedAt(
            issue.getCreatedAt()
        );

        response.setUpdatedAt(
            issue.getUpdatedAt()
        );

        response.setOverdue(
            isOverdue(issue)
        );

        return response;
    }

    // =========================
    // LẤY DANH SÁCH MY TASKS
    // =========================

    public List<MyTaskResponse> getMyTasks() {

        UserEntity currentUser = requireAccess();

        List<IssueEntity> issues =
            issueRepository
                .findByAssignee_UserIdAndProject_DeletedAtIsNullAndProject_Workspace_DeletedAtIsNull(
                    currentUser.getUserId()
                );

        List<MyTaskResponse> result =
            new ArrayList<>();

        Map<Long, Boolean> projectPermissions =
            new LinkedHashMap<>();

        for (IssueEntity issue : issues) {

            Long projectId =
                issue.getProject().getProjectId();

            boolean allowed =
                projectPermissions.computeIfAbsent(
                    projectId,
                    this::canAccessProject
                );

            if (allowed) {

                result.add(
                    toResponse(issue)
                );
            }
        }

        result.sort(

            Comparator
                .comparing(MyTaskResponse::isOverdue)
                .reversed()

                .thenComparing(
                    MyTaskResponse::getDueDate,
                    Comparator.nullsLast(
                        Comparator.naturalOrder()
                    )
                )

                .thenComparing(
                    MyTaskResponse::getIssueId
                )
        );

        return result;
    }

    // =========================
    // THỐNG KÊ MY TASKS
    // =========================

    public Map<String, Object> getStatistics() {

        List<MyTaskResponse> tasks =
            getMyTasks();

        long total = tasks.size();

        long todo = tasks.stream()

            .filter(task ->
                "TODO".equals(
                    task.getStatusCategory()
                )
            )

            .count();

        long inProgress = tasks.stream()

            .filter(task ->
                "IN_PROGRESS".equals(
                    task.getStatusCategory()
                )
            )

            .count();

        long review = tasks.stream()

            .filter(task ->
                "REVIEW".equals(
                    task.getStatusCategory()
                )
            )

            .count();

        long done = tasks.stream()

            .filter(task ->
                "DONE".equals(
                    task.getStatusCategory()
                )
            )

            .count();

        long overdue = tasks.stream()

            .filter(MyTaskResponse::isOverdue)

            .count();

        long noDeadline = tasks.stream()

            .filter(task ->
                task.getDueDate() == null
            )

            .count();

        long projectCount = tasks.stream()

            .map(MyTaskResponse::getProjectId)

            .distinct()

            .count();

        double completionRate = total == 0

            ? 0.0

            : Math.round(
                done * 1000.0 / total
            ) / 10.0;

        Map<String, Object> statistics =
            new LinkedHashMap<>();

        statistics.put("total", total);

        statistics.put("todo", todo);

        statistics.put("inProgress", inProgress);

        statistics.put("review", review);

        statistics.put("done", done);

        statistics.put("overdue", overdue);

        statistics.put("noDeadline", noDeadline);

        statistics.put("projectCount", projectCount);

        statistics.put(
            "completionRate",
            completionRate
        );

        return statistics;
    }
}