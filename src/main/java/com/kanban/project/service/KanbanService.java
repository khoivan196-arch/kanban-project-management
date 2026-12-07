package com.kanban.project.service;

import com.kanban.project.entity.*;
import com.kanban.project.repository.*;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
@Transactional(readOnly = true)
public class KanbanService {

    private final ProjectService projectService;

    private final ProjectRepository projectRepository;

    private final ProjectMemberRepository memberRepository;

    private final BoardColumnRepository columnRepository;

    private final IssueRepository issueRepository;

    private final RealtimeService realtimeService;

    public KanbanService(
        ProjectService projectService,
        ProjectRepository projectRepository,
        ProjectMemberRepository memberRepository,
        BoardColumnRepository columnRepository,
        IssueRepository issueRepository,
        RealtimeService realtimeService
    ) {

        this.projectService = projectService;
        this.projectRepository = projectRepository;
        this.memberRepository = memberRepository;
        this.columnRepository = columnRepository;
        this.issueRepository = issueRepository;
        this.realtimeService = realtimeService;
    }

    public String getEffectiveRole(Long projectId) {

        projectService.requireProjectRead(projectId);

        UserEntity user = projectService.getCurrentUser();

        if (projectService.isClient(user)) {

            return "VIEWER";
        }

        return projectService.getProjectRole(projectId);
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

        return projects.stream().map(project -> {

            Map<String, Object> data =
                new LinkedHashMap<>();

            data.put(
                "projectId",
                project.getProjectId()
            );

            data.put(
                "projectKey",
                project.getProjectKey()
            );

            data.put(
                "name",
                project.getName()
            );

            return data;

        }).toList();
    }

    public BoardColumnEntity findColumn(
        Long projectId,
        Long columnId
    ) {

        return columnRepository
            .findByColumnIdAndProject_ProjectId(
                columnId,
                projectId
            )
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Không tìm thấy cột Kanban"
            ));
    }

    public Map<String, Object> issueResponse(
        IssueEntity issue
    ) {

        Map<String, Object> data =
            new LinkedHashMap<>();

        data.put(
            "issueId",
            issue.getIssueId()
        );

        data.put(
            "issueKey",
            issue.getIssueKey()
        );

        data.put(
            "title",
            issue.getTitle()
        );

        data.put(
            "description",
            issue.getDescription()
        );

        data.put(
            "issueType",
            issue.getIssueType()
        );

        data.put(
            "priority",
            issue.getPriority()
        );

        data.put(
            "projectId",
            issue.getProject().getProjectId()
        );

        data.put(
            "columnId",
            issue.getColumn().getColumnId()
        );

        data.put(
            "reporterName",
            issue.getReporter().getFullName()
        );

        data.put(
            "assigneeId",
            issue.getAssignee() == null
                ? null
                : issue.getAssignee().getUserId()
        );

        data.put(
            "assigneeName",
            issue.getAssignee() == null
                ? null
                : issue.getAssignee().getFullName()
        );

        data.put(
            "reviewerId",
            issue.getReviewer() == null
                ? null
                : issue.getReviewer().getUserId()
        );

        data.put(
            "reviewerName",
            issue.getReviewer() == null
                ? null
                : issue.getReviewer().getFullName()
        );

        data.put(
            "startDate",
            issue.getStartDate()
        );

        data.put(
            "dueDate",
            issue.getDueDate()
        );

        data.put(
            "position",
            issue.getPosition()
        );

        data.put(
            "createdAt",
            issue.getCreatedAt()
        );

        data.put(
            "updatedAt",
            issue.getUpdatedAt()
        );

        return data;
    }

    public Map<String, Object> getBoard(
        Long projectId
    ) {

        ProjectEntity project =
            projectService.requireProjectRead(projectId);

        String role =
            getEffectiveRole(projectId);

        List<BoardColumnEntity> columns =
            columnRepository
                .findByProject_ProjectIdOrderByPositionAsc(
                    projectId
                );

        List<IssueEntity> issues =
            issueRepository
                .findByProject_ProjectIdOrderByPositionAscIssueIdAsc(
                    projectId
                );

        List<Map<String, Object>> columnData =
            columns.stream().map(column -> {

                Map<String, Object> data =
                    new LinkedHashMap<>();

                data.put(
                    "columnId",
                    column.getColumnId()
                );

                data.put(
                    "name",
                    column.getName()
                );

                data.put(
                    "position",
                    column.getPosition()
                );

                data.put(
                    "statusCategory",
                    column.getStatusCategory()
                );

                data.put(
                    "issues",
                    issues.stream()

                        .filter(issue ->
                            issue.getColumn()
                                .getColumnId()
                                .equals(column.getColumnId())
                        )

                        .map(this::issueResponse)

                        .toList()
                );

                return data;

            }).toList();

        Map<String, Object> result =
            new LinkedHashMap<>();

        result.put(
            "projectId",
            projectId
        );

        result.put(
            "projectKey",
            project.getProjectKey()
        );

        result.put(
            "projectName",
            project.getName()
        );

        result.put(
            "currentRole",
            role
        );

        result.put(
            "columns",
            columnData
        );

        return result;
    }

    public List<Map<String, Object>> getAssignableUsers(
        Long projectId
    ) {

        String role =
            getEffectiveRole(projectId);

        if (!Set.of(
                "ADMIN",
                "OWNER_PM",
                "TEAM_LEAD"
            ).contains(role)) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Bạn không có quyền phân công"
            );
        }

        return memberRepository
            .findMembersWithUser(projectId)
            .stream()

            .filter(member ->
                !"VIEWER".equals(
                    member.getProjectRole()
                )
            )

            .map(ProjectMemberEntity::getUser)

            .filter(user ->
                Boolean.TRUE.equals(
                    user.getActive()
                )
            )

            .filter(user ->
                !"CLIENT".equalsIgnoreCase(
                    user.getJobPosition()
                )
            )

            .map(user -> {

                Map<String, Object> data =
                    new LinkedHashMap<>();

                data.put(
                    "userId",
                    user.getUserId()
                );

                data.put(
                    "fullName",
                    user.getFullName()
                );

                data.put(
                    "jobPosition",
                    user.getJobPosition()
                );

                return data;

            }).toList();
    }

    @Transactional
    public void renameColumn(
        Long projectId,
        Long columnId,
        String name
    ) {

        projectService.requireProjectManage(projectId);

        UserEntity currentUser =
            projectService.getCurrentUser();

        if (name == null
                || name.isBlank()
                || name.trim().length() > 100) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Tên cột không hợp lệ"
            );
        }

        BoardColumnEntity column =
            findColumn(
                projectId,
                columnId
            );

        if (columnRepository
                .existsByProject_ProjectIdAndNameIgnoreCaseAndColumnIdNot(
                    projectId,
                    name.trim(),
                    columnId
                )) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Tên cột đã tồn tại"
            );
        }

        column.setName(name.trim());

        columnRepository.saveAndFlush(column);

        realtimeService.publishProjectEvent(
            "COLUMN_UPDATED",
            projectId,
            null,
            currentUser.getUserId()
        );
    }
}