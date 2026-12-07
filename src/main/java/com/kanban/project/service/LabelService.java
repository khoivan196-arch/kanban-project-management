package com.kanban.project.service;

import com.kanban.project.dto.LabelRequest;

import com.kanban.project.entity.LabelEntity;
import com.kanban.project.entity.IssueEntity;
import com.kanban.project.entity.IssueLabelEntity;
import com.kanban.project.entity.IssueLabelId;
import com.kanban.project.entity.ProjectEntity;

import com.kanban.project.repository.LabelRepository;
import com.kanban.project.repository.IssueLabelRepository;
import com.kanban.project.repository.IssueRepository;
import com.kanban.project.repository.ProjectRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.Objects;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class LabelService {

    private final LabelRepository labelRepository;

    private final IssueLabelRepository issueLabelRepository;

    private final IssueRepository issueRepository;

    private final ProjectRepository projectRepository;

    private final ProjectService projectService;

    private final KanbanService kanbanService;

    private final RealtimeService realtimeService;

    private static final Set<String> MANAGER_ROLES = Set.of(
        "ADMIN",
        "OWNER_PM",
        "TEAM_LEAD"
    );

    private static final Set<String> DELETE_ROLES = Set.of(
        "ADMIN",
        "OWNER_PM"
    );

    public LabelService(
        LabelRepository labelRepository,
        IssueLabelRepository issueLabelRepository,
        IssueRepository issueRepository,
        ProjectRepository projectRepository,
        ProjectService projectService,
        KanbanService kanbanService,
        RealtimeService realtimeService
    ) {

        this.labelRepository = labelRepository;
        this.issueLabelRepository = issueLabelRepository;
        this.issueRepository = issueRepository;
        this.projectRepository = projectRepository;
        this.projectService = projectService;
        this.kanbanService = kanbanService;
        this.realtimeService = realtimeService;
    }

    private ProjectEntity requireProject(
        Long projectId
    ) {

        projectService.requireProjectRead(projectId);

        return projectRepository.findById(projectId)

            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Không tìm thấy dự án"
            ));
    }

    private LabelEntity requireLabel(
        Long projectId,
        Long labelId
    ) {

        return labelRepository

            .findByLabelIdAndProject_ProjectId(
                labelId,
                projectId
            )

            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Không tìm thấy nhãn trong dự án"
            ));
    }

    private IssueEntity requireIssue(
        Long projectId,
        Long issueId
    ) {

        projectService.requireProjectRead(projectId);

        return issueRepository

            .findByIssueIdAndProject_ProjectId(
                issueId,
                projectId
            )

            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Không tìm thấy công việc"
            ));
    }

    private void requireManagePermission(
        Long projectId
    ) {

        String role =
            kanbanService.getEffectiveRole(projectId);

        if (!MANAGER_ROLES.contains(role)) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Bạn không có quyền quản lý nhãn"
            );
        }
    }

    private void requireDeletePermission(
        Long projectId
    ) {

        String role =
            kanbanService.getEffectiveRole(projectId);

        if (!DELETE_ROLES.contains(role)) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Bạn không có quyền xóa nhãn"
            );
        }
    }

    private void requireIssueEditPermission(
        Long projectId,
        IssueEntity issue
    ) {

        String role =
            kanbanService.getEffectiveRole(projectId);

        if (MANAGER_ROLES.contains(role)) {

            return;
        }

        Long currentUserId = projectService
            .getCurrentUser()
            .getUserId();

        if ("MEMBER".equals(role)
                && issue.getAssignee() != null
                && Objects.equals(
                    issue.getAssignee().getUserId(),
                    currentUserId
                )) {

            return;
        }

        throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Bạn không có quyền chỉnh sửa nhãn của công việc này"
        );
    }

    private Map<String, Object> toResponse(
        LabelEntity label
    ) {

        Map<String, Object> result =
            new LinkedHashMap<>();

        result.put(
            "labelId",
            label.getLabelId()
        );

        result.put(
            "projectId",
            label.getProject().getProjectId()
        );

        result.put(
            "name",
            label.getName()
        );

        result.put(
            "color",
            label.getColor()
        );

        return result;
    }

    // =========================
    // GỬI SỰ KIỆN REALTIME
    // =========================

    private void publishEvent(
        String eventType,
        Long projectId,
        Long issueId
    ) {

        Long actorId = projectService
            .getCurrentUser()
            .getUserId();

        realtimeService.publishProjectEvent(
            eventType,
            projectId,
            issueId,
            actorId
        );
    }

    // =========================
    // LẤY DANH SÁCH NHÃN
    // =========================

    public List<Map<String, Object>> getLabels(
        Long projectId
    ) {

        projectService.requireProjectRead(projectId);

        return labelRepository

            .findByProject_ProjectIdOrderByNameAsc(
                projectId
            )

            .stream()

            .map(this::toResponse)

            .toList();
    }

    // =========================
    // LẤY CHI TIẾT NHÃN
    // =========================

    public Map<String, Object> getLabel(
        Long projectId,
        Long labelId
    ) {

        projectService.requireProjectRead(projectId);

        LabelEntity label = requireLabel(
            projectId,
            labelId
        );

        return toResponse(label);
    }

    // =========================
    // TẠO NHÃN
    // =========================

    @Transactional
    public Map<String, Object> createLabel(
        Long projectId,
        LabelRequest request
    ) {

        ProjectEntity project =
            requireProject(projectId);

        requireManagePermission(projectId);

        String name =
            request.getName().trim();

        String color =
            request.getColor()
                .toLowerCase(Locale.ROOT);

        if (labelRepository
                .existsByProject_ProjectIdAndNameIgnoreCase(
                    projectId,
                    name
                )) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Tên nhãn đã tồn tại trong dự án"
            );
        }

        LabelEntity label =
            new LabelEntity();

        label.setProject(project);

        label.setName(name);

        label.setColor(color);

        LabelEntity saved =
            labelRepository.saveAndFlush(label);

        publishEvent(
            "LABEL_CREATED",
            projectId,
            null
        );

        return toResponse(saved);
    }

    // =========================
    // CẬP NHẬT NHÃN
    // =========================

    @Transactional
    public Map<String, Object> updateLabel(
        Long projectId,
        Long labelId,
        LabelRequest request
    ) {

        projectService.requireProjectRead(projectId);

        requireManagePermission(projectId);

        LabelEntity label = requireLabel(
            projectId,
            labelId
        );

        String name =
            request.getName().trim();

        String color =
            request.getColor()
                .toLowerCase(Locale.ROOT);

        if (labelRepository
                .existsByProject_ProjectIdAndNameIgnoreCaseAndLabelIdNot(
                    projectId,
                    name,
                    labelId
                )) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Tên nhãn đã tồn tại trong dự án"
            );
        }

        label.setName(name);

        label.setColor(color);

        LabelEntity saved =
            labelRepository.saveAndFlush(label);

        publishEvent(
            "LABEL_UPDATED",
            projectId,
            null
        );

        return toResponse(saved);
    }

    // =========================
    // XÓA NHÃN
    // =========================

    @Transactional
    public void deleteLabel(
        Long projectId,
        Long labelId
    ) {

        projectService.requireProjectRead(projectId);

        requireDeletePermission(projectId);

        LabelEntity label = requireLabel(
            projectId,
            labelId
        );

        issueLabelRepository.deleteByLabel_LabelId(
            labelId
        );

        issueLabelRepository.flush();

        labelRepository.delete(label);

        publishEvent(
            "LABEL_DELETED",
            projectId,
            null
        );
    }

    // =========================
    // LẤY NHÃN CỦA CÔNG VIỆC
    // =========================

    public List<Map<String, Object>> getIssueLabels(
        Long projectId,
        Long issueId
    ) {

        requireIssue(
            projectId,
            issueId
        );

        return issueLabelRepository

            .findByIssue_IssueId(issueId)

            .stream()

            .map(IssueLabelEntity::getLabel)

            .map(this::toResponse)

            .toList();
    }

    // =========================
    // GẮN NHÃN VÀO CÔNG VIỆC
    // =========================

    @Transactional
    public List<Map<String, Object>> addLabelToIssue(
        Long projectId,
        Long issueId,
        Long labelId
    ) {

        IssueEntity issue = requireIssue(
            projectId,
            issueId
        );

        requireIssueEditPermission(
            projectId,
            issue
        );

        LabelEntity label = requireLabel(
            projectId,
            labelId
        );

        IssueLabelId id = new IssueLabelId(
            issueId,
            labelId
        );

        if (!issueLabelRepository.existsById(id)) {

            IssueLabelEntity issueLabel =
                new IssueLabelEntity(
                    issue,
                    label
                );

            issueLabelRepository.saveAndFlush(
                issueLabel
            );

            publishEvent(
                "ISSUE_LABEL_CHANGED",
                projectId,
                issueId
            );
        }

        return getIssueLabels(
            projectId,
            issueId
        );
    }

    // =========================
    // GỠ NHÃN KHỎI CÔNG VIỆC
    // =========================

    @Transactional
    public List<Map<String, Object>> removeLabelFromIssue(
        Long projectId,
        Long issueId,
        Long labelId
    ) {

        IssueEntity issue = requireIssue(
            projectId,
            issueId
        );

        requireIssueEditPermission(
            projectId,
            issue
        );

        requireLabel(
            projectId,
            labelId
        );

        IssueLabelId id = new IssueLabelId(
            issueId,
            labelId
        );

        if (issueLabelRepository.existsById(id)) {

            issueLabelRepository.deleteById(id);

            issueLabelRepository.flush();

            publishEvent(
                "ISSUE_LABEL_CHANGED",
                projectId,
                issueId
            );
        }

        return getIssueLabels(
            projectId,
            issueId
        );
    }

    // =========================
    // LẤY TOÀN BỘ NHÃN CỦA
    // CÁC CÔNG VIỆC TRONG DỰ ÁN
    // =========================

    public Map<Long, List<Map<String, Object>>> getProjectIssueLabels(
        Long projectId
    ) {

        projectService.requireProjectRead(projectId);

        Map<Long, List<Map<String, Object>>> result =
            new LinkedHashMap<>();

        List<IssueLabelEntity> issueLabels =
            issueLabelRepository
                .findByIssue_Project_ProjectId(
                    projectId
                );

        for (IssueLabelEntity issueLabel : issueLabels) {

            Long issueId = issueLabel
                .getIssue()
                .getIssueId();

            result.computeIfAbsent(
                issueId,
                key -> new ArrayList<>()
            ).add(
                toResponse(issueLabel.getLabel())
            );
        }

        return result;
    }
}