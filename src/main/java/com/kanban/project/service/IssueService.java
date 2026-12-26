package com.kanban.project.service;

import com.kanban.project.dto.IssueRequest;
import com.kanban.project.entity.*;
import com.kanban.project.repository.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
@Transactional(readOnly = true)
public class IssueService {

    private final IssueRepository issueRepository;

    private final BoardColumnRepository columnRepository;

    private final ProjectMemberRepository memberRepository;

    private final ProjectService projectService;

    private final KanbanService kanbanService;

    private final EntityManager entityManager;

    private final RealtimeService realtimeService;

    private final NotificationService notificationService;

    private static final Set<String> TYPES = Set.of(
        "TASK",
        "BUG",
        "STORY"
    );

    private static final Set<String> PRIORITIES = Set.of(
        "HIGHEST",
        "HIGH",
        "MEDIUM",
        "LOW",
        "LOWEST"
    );

    private static final Set<String> MANAGER_ROLES = Set.of(
        "ADMIN",
        "OWNER_PM",
        "TEAM_LEAD"
    );

    public IssueService(
        IssueRepository issueRepository,
        BoardColumnRepository columnRepository,
        ProjectMemberRepository memberRepository,
        ProjectService projectService,
        KanbanService kanbanService,
        EntityManager entityManager,
        RealtimeService realtimeService,
        NotificationService notificationService
    ) {

        this.issueRepository = issueRepository;

        this.columnRepository = columnRepository;

        this.memberRepository = memberRepository;

        this.projectService = projectService;

        this.kanbanService = kanbanService;

        this.entityManager = entityManager;

        this.realtimeService = realtimeService;

        this.notificationService = notificationService;
    }

    // =========================
    // KHÓA DỰ ÁN
    // =========================

    private ProjectEntity lockProject(Long projectId) {

        ProjectEntity project =
            projectService.requireProjectRead(projectId);

        entityManager.refresh(
            project,
            LockModeType.PESSIMISTIC_WRITE
        );

        if (project.getDeletedAt() != null
                || project.getWorkspace().getDeletedAt() != null) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Dự án không còn hoạt động"
            );
        }

        return project;
    }

    // =========================
    // TÌM CÔNG VIỆC
    // =========================

    private IssueEntity findIssue(
        Long projectId,
        Long issueId
    ) {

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

    // =========================
    // TỪ CHỐI QUYỀN TRUY CẬP
    // =========================

    private void forbidden() {

        throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Bạn không có quyền thực hiện chức năng này"
        );
    }

    // =========================
    // KIỂM TRA QUYỀN PHÂN CÔNG
    // =========================

    private boolean canAssign(String role) {

        return MANAGER_ROLES.contains(role);
    }

    // =========================
    // KIỂM TRA QUYỀN CHỈNH SỬA
    // =========================

    private void requireEdit(
        String role,
        IssueEntity issue
    ) {

        if (MANAGER_ROLES.contains(role)) {

            return;
        }

        Long userId = projectService
            .getCurrentUser()
            .getUserId();

        if ("MEMBER".equals(role)

                && issue.getAssignee() != null

                && userId.equals(
                    issue.getAssignee().getUserId()
                )) {

            return;
        }

        forbidden();
    }

    // =========================
    // CHUẨN HÓA DỮ LIỆU
    // =========================

    private String normalize(
        String value,
        Set<String> allowed,
        String message
    ) {

        String result = value == null

            ? ""

            : value.trim().toUpperCase(Locale.ROOT);

        if (!allowed.contains(result)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
            );
        }

        return result;
    }

    // =========================
    // KIỂM TRA DỮ LIỆU REQUEST
    // =========================

    private void validateRequest(
        IssueRequest request
    ) {

        if (request.getTitle() == null

                || request.getTitle().isBlank()) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Tiêu đề không được để trống"
            );
        }

        if (request.getTitle().trim().length() > 255) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Tiêu đề không được vượt quá 255 ký tự"
            );
        }

        if (request.getStartDate() != null

                && request.getDueDate() != null

                && request.getDueDate()
                    .isBefore(request.getStartDate())) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Hạn hoàn thành không hợp lệ"
            );
        }
    }

    // =========================
    // KIỂM TRA NGƯỜI ĐƯỢC GIAO
    // =========================

    private UserEntity resolveUser(
        Long projectId,
        Long userId
    ) {

        if (userId == null) {

            return null;
        }

        ProjectMemberEntity member =

            memberRepository

                .findByProject_ProjectIdAndUser_UserId(
                    projectId,
                    userId
                )

                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Người dùng không thuộc dự án"
                ));

        UserEntity user = member.getUser();

        if ("VIEWER".equals(member.getProjectRole())

                || "CLIENT".equalsIgnoreCase(
                    user.getJobPosition()
                )

                || !Boolean.TRUE.equals(user.getActive())) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Không thể phân công cho người dùng này"
            );
        }

        return user;
    }

    // =========================
    // LẤY ID NGƯỜI DÙNG
    // =========================

    private Long getUserId(UserEntity user) {

        return user == null

            ? null

            : user.getUserId();
    }

    // =========================
    // KIỂM TRA NGƯỜI NHẬN THÔNG BÁO
    // =========================

    private boolean canReceiveNotification(
        Long projectId,
        UserEntity recipient
    ) {

        if (recipient == null

                || recipient.getUserId() == null

                || !Boolean.TRUE.equals(recipient.getActive())) {

            return false;
        }

        if ("ADMIN".equals(recipient.getSystemRole())) {

            return true;
        }

        return memberRepository

            .findByProject_ProjectIdAndUser_UserId(
                projectId,
                recipient.getUserId()
            )

            .isPresent();
    }

    // =========================
    // GỬI THÔNG BÁO CÁ NHÂN
    // =========================

    private void notifyUser(
        UserEntity recipient,
        IssueEntity issue,
        String type,
        String content,
        Long actorId,
        Set<Long> notifiedUsers
    ) {

        if (recipient == null) {

            return;
        }

        Long recipientId = recipient.getUserId();

        if (recipientId == null

                || Objects.equals(recipientId, actorId)

                || notifiedUsers.contains(recipientId)) {

            return;
        }

        Long projectId =
            issue.getProject().getProjectId();

        if (!canReceiveNotification(
                projectId,
                recipient
            )) {

            return;
        }

        notificationService.createNotification(
            recipient,
            issue,
            type,
            content,
            actorId
        );

        notifiedUsers.add(recipientId);
    }

    // =========================
    // THÔNG BÁO PHÂN CÔNG
    // =========================

    private void notifyAssignmentChanges(
        IssueEntity issue,
        Long oldAssigneeId,
        Long oldReviewerId,
        UserEntity actor,
        boolean creating
    ) {

        Set<Long> notifiedUsers =
            new HashSet<>();

        Long actorId =
            actor.getUserId();

        String issueText =

            issue.getIssueKey()

            + ": "

            + issue.getTitle();

        Long newAssigneeId =
            getUserId(issue.getAssignee());

        Long newReviewerId =
            getUserId(issue.getReviewer());

        boolean assigneeChanged =

            newAssigneeId != null

            && !Objects.equals(
                oldAssigneeId,
                newAssigneeId
            );

        boolean reviewerChanged =

            newReviewerId != null

            && !Objects.equals(
                oldReviewerId,
                newReviewerId
            );

        // Một người đồng thời được giao việc và review

        if (assigneeChanged

                && reviewerChanged

                && Objects.equals(
                    newAssigneeId,
                    newReviewerId
                )) {

            notifyUser(
                issue.getAssignee(),
                issue,
                "ISSUE_ASSIGNED",

                actor.getFullName()

                    + " đã giao cho bạn công việc và nhiệm vụ review "

                    + issueText,

                actorId,
                notifiedUsers
            );

            return;
        }

        // Thông báo giao công việc

        if (assigneeChanged) {

            boolean newBug =

                creating

                && "BUG".equals(issue.getIssueType());

            String type = newBug

                ? "BUG_CREATED"

                : "ISSUE_ASSIGNED";

            String content = newBug

                ? actor.getFullName()

                    + " đã tạo và giao cho bạn lỗi "

                    + issueText

                : actor.getFullName()

                    + " đã giao cho bạn công việc "

                    + issueText;

            notifyUser(
                issue.getAssignee(),
                issue,
                type,
                content,
                actorId,
                notifiedUsers
            );
        }

        // Thông báo giao nhiệm vụ review

        if (reviewerChanged) {

            notifyUser(
                issue.getReviewer(),
                issue,
                "REVIEW_ASSIGNED",

                actor.getFullName()

                    + " đã chỉ định bạn review công việc "

                    + issueText,

                actorId,
                notifiedUsers
            );
        }
    }

    // =========================
    // THÔNG BÁO THAY ĐỔI TRẠNG THÁI
    // =========================

    private void notifyColumnMoved(
        IssueEntity issue,
        String oldStatus,
        String newStatus,
        UserEntity actor,
        String role
    ) {
        Long projectId = issue.getProject().getProjectId();
        Long actorId = actor.getUserId();
        Set<Long> notifiedUsers = new HashSet<>();

        String content = actor.getFullName()
            + " đã chuyển công việc " + issue.getIssueKey()
            + ": " + issue.getTitle()
            + " sang cột " + issue.getColumn().getName() + ".";

        String type = "DONE".equals(newStatus) && !Objects.equals(oldStatus, newStatus)
            ? "ISSUE_COMPLETED"
            : "ISSUE_MOVED";

        if ("MEMBER".equals(role)) {
            for (String recipientRole : List.of("OWNER_PM", "TEAM_LEAD")) {
                memberRepository
                    .findByProject_ProjectIdAndProjectRole(projectId, recipientRole)
                    .ifPresent(member -> notifyUser(
                        member.getUser(), issue, type, content, actorId, notifiedUsers
                    ));
            }
            return;
        }

        if ("OWNER_PM".equals(role) || "TEAM_LEAD".equals(role)) {
            UserEntity assignee = issue.getAssignee();
            if (assignee == null || assignee.getUserId() == null) {
                return;
            }

            boolean assigneeIsMember = memberRepository
                .findByProject_ProjectIdAndUser_UserId(projectId, assignee.getUserId())
                .map(member -> "MEMBER".equals(member.getProjectRole()))
                .orElse(false);

            if (assigneeIsMember) {
                notifyUser(assignee, issue, type, content, actorId, notifiedUsers);
            }
            return;
        }

        // Giữ hành vi cũ cho các vai trò ngoài hai nhánh trên.
        notifyStatusChanged(issue, oldStatus, newStatus, actor);
    }

    private void notifyStatusChanged(
        IssueEntity issue,
        String oldStatus,
        String newStatus,
        UserEntity actor
    ) {

        if (Objects.equals(
                oldStatus,
                newStatus
            )) {

            return;
        }

        Set<Long> notifiedUsers =
            new HashSet<>();

        Long actorId =
            actor.getUserId();

        String issueText =

            issue.getIssueKey()

            + ": "

            + issue.getTitle();

        // Công việc chuyển sang REVIEW

        if ("REVIEW".equals(newStatus)) {

            notifyUser(
                issue.getReviewer(),
                issue,
                "ISSUE_REVIEW_REQUIRED",

                actor.getFullName()

                    + " đã chuyển công việc "

                    + issueText

                    + " sang Review. Vui lòng kiểm tra.",

                actorId,
                notifiedUsers
            );

            return;
        }

        // Công việc chuyển sang DONE

        if ("DONE".equals(newStatus)) {

            String content =

                actor.getFullName()

                + " đã chuyển công việc "

                + issueText

                + " sang trạng thái hoàn thành.";

            notifyUser(
                issue.getReporter(),
                issue,
                "ISSUE_COMPLETED",
                content,
                actorId,
                notifiedUsers
            );

            notifyUser(
                issue.getAssignee(),
                issue,
                "ISSUE_COMPLETED",
                content,
                actorId,
                notifiedUsers
            );

            return;
        }

        // Công việc chuyển sang trạng thái khác

        notifyUser(
            issue.getAssignee(),
            issue,
            "ISSUE_MOVED",

            actor.getFullName()

                + " đã chuyển công việc "

                + issueText

                + " sang cột "

                + issue.getColumn().getName(),

            actorId,
            notifiedUsers
        );
    }

    // =========================
    // ÁP DỤNG DỮ LIỆU REQUEST
    // =========================

    private void applyRequest(
        IssueEntity issue,
        IssueRequest request,
        String role
    ) {

        validateRequest(request);

        issue.setTitle(
            request.getTitle().trim()
        );

        issue.setDescription(
            request.getDescription()
        );

        issue.setIssueType(
            normalize(
                request.getIssueType(),
                TYPES,
                "Loại công việc không hợp lệ"
            )
        );

        issue.setPriority(
            normalize(
                request.getPriority(),
                PRIORITIES,
                "Độ ưu tiên không hợp lệ"
            )
        );

        issue.setStartDate(
            request.getStartDate()
        );

        issue.setDueDate(
            request.getDueDate()
        );

        Long projectId =
            issue.getProject().getProjectId();

        if (canAssign(role)) {

            issue.setAssignee(
                resolveUser(
                    projectId,
                    request.getAssigneeId()
                )
            );

            issue.setReviewer(
                resolveUser(
                    projectId,
                    request.getReviewerId()
                )
            );

        } else {

            if (!Objects.equals(
                    getUserId(issue.getAssignee()),
                    request.getAssigneeId()
                )

                || !Objects.equals(
                    getUserId(issue.getReviewer()),
                    request.getReviewerId()
                )) {

                forbidden();
            }
        }
    }

    // =========================
    // XEM CHI TIẾT CÔNG VIỆC
    // =========================

    public Map<String, Object> getById(
        Long projectId,
        Long issueId
    ) {

        projectService.requireProjectRead(projectId);

        return kanbanService.issueResponse(
            findIssue(projectId, issueId)
        );
    }

    // =========================
    // TẠO CÔNG VIỆC
    // =========================

    @Transactional
    public Map<String, Object> create(
        Long projectId,
        IssueRequest request
    ) {

        ProjectEntity project =
            lockProject(projectId);

        String role =
            kanbanService.getEffectiveRole(projectId);

        if ("VIEWER".equals(role)) {

            forbidden();
        }

        UserEntity currentUser =
            projectService.getCurrentUser();

        BoardColumnEntity column =

            columnRepository

                .findFirstByProject_ProjectIdAndStatusCategoryOrderByPositionAsc(
                    projectId,
                    "TODO"
                )

                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Dự án chưa có cột TO DO"
                ));

        IssueEntity issue =
            new IssueEntity();

        issue.setProject(project);

        issue.setColumn(column);

        issue.setReporter(currentUser);

        issue.setIssueKey(

            project.getProjectKey()

            + "-"

            + UUID.randomUUID()

                .toString()

                .replace("-", "")

                .substring(0, 20)

                .toUpperCase(Locale.ROOT)
        );

        issue.setPosition(

            issueRepository.findMaxPosition(
                column.getColumnId()
            ) + 1
        );

        applyRequest(
            issue,
            request,
            role
        );

        issueRepository.saveAndFlush(issue);

        // Tạo thông báo phân công

        notifyAssignmentChanges(
            issue,
            null,
            null,
            currentUser,
            true
        );

        // Đồng bộ Kanban Board

        realtimeService.publishProjectEvent(
            "ISSUE_CREATED",
            projectId,
            issue.getIssueId(),
            currentUser.getUserId()
        );

        return kanbanService.issueResponse(issue);
    }

    // =========================
    // CẬP NHẬT CÔNG VIỆC
    // =========================

    @Transactional
    public Map<String, Object> update(
        Long projectId,
        Long issueId,
        IssueRequest request
    ) {

        lockProject(projectId);

        String role =
            kanbanService.getEffectiveRole(projectId);

        IssueEntity issue =
            findIssue(projectId, issueId);

        requireEdit(role, issue);

        UserEntity currentUser =
            projectService.getCurrentUser();

        Long oldAssigneeId =
            getUserId(issue.getAssignee());

        Long oldReviewerId =
            getUserId(issue.getReviewer());

        applyRequest(
            issue,
            request,
            role
        );

        issueRepository.saveAndFlush(issue);

        Long newAssigneeId =
            getUserId(issue.getAssignee());

        Long newReviewerId =
            getUserId(issue.getReviewer());

        boolean assignmentChanged =

            !Objects.equals(
                oldAssigneeId,
                newAssigneeId
            )

            || !Objects.equals(
                oldReviewerId,
                newReviewerId
            );

        // Thông báo khi thay đổi người được giao

        if (assignmentChanged) {

            notifyAssignmentChanges(
                issue,
                oldAssigneeId,
                oldReviewerId,
                currentUser,
                false
            );
        }

        String eventType = assignmentChanged

            ? "ISSUE_ASSIGNED"

            : "ISSUE_UPDATED";

        // Đồng bộ Kanban Board

        realtimeService.publishProjectEvent(
            eventType,
            projectId,
            issueId,
            currentUser.getUserId()
        );

        return kanbanService.issueResponse(issue);
    }

    // =========================
    // KÉO THẢ CÔNG VIỆC
    // =========================

    @Transactional
    public Map<String, Object> move(
        Long projectId,
        Long issueId,
        Long targetColumnId,
        Integer targetPosition
    ) {

        lockProject(projectId);

        String role =
            kanbanService.getEffectiveRole(projectId);

        IssueEntity issue =
            findIssue(projectId, issueId);

        requireEdit(role, issue);

        UserEntity currentUser =
            projectService.getCurrentUser();

        BoardColumnEntity targetColumn =

            kanbanService.findColumn(
                projectId,
                targetColumnId
            );

        Long oldColumnId =
            issue.getColumn().getColumnId();

        String oldStatus =
            issue.getColumn().getStatusCategory();

        String newStatus =
            targetColumn.getStatusCategory();

        List<IssueEntity> targetIssues =

            new ArrayList<>(

                issueRepository

                    .findByColumn_ColumnIdOrderByPositionAscIssueIdAsc(
                        targetColumnId
                    )
            );

        targetIssues.removeIf(item ->

            item.getIssueId().equals(issueId)
        );

        int index = targetPosition == null

            ? targetIssues.size()

            : Math.max(
                0,
                Math.min(
                    targetPosition,
                    targetIssues.size()
                )
            );

        issue.setColumn(targetColumn);

        targetIssues.add(index, issue);

        // Cập nhật vị trí cột đích

        for (int i = 0; i < targetIssues.size(); i++) {

            targetIssues.get(i).setPosition(i);
        }

        issueRepository.saveAll(targetIssues);

        // Cập nhật vị trí cột cũ

        if (!oldColumnId.equals(targetColumnId)) {

            List<IssueEntity> oldIssues =

                issueRepository

                    .findByColumn_ColumnIdOrderByPositionAscIssueIdAsc(
                        oldColumnId
                    );

            oldIssues.removeIf(item ->

                item.getIssueId().equals(issueId)
            );

            for (int i = 0; i < oldIssues.size(); i++) {

                oldIssues.get(i).setPosition(i);
            }

            issueRepository.saveAll(oldIssues);
        }

        issueRepository.flush();

        // Thông báo khi thay đổi trạng thái

        if (!oldColumnId.equals(targetColumnId)) {

            notifyColumnMoved(issue, oldStatus, newStatus, currentUser, role);
        }

        // Đồng bộ Kanban Board

        realtimeService.publishProjectEvent(
            "ISSUE_MOVED",
            projectId,
            issueId,
            currentUser.getUserId()
        );

        return kanbanService.issueResponse(issue);
    }

    // =========================
    // XÓA CÔNG VIỆC
    // =========================

    @Transactional
    public void delete(
        Long projectId,
        Long issueId
    ) {

        lockProject(projectId);

        String role =
            kanbanService.getEffectiveRole(projectId);

        if (!Set.of(
                "ADMIN",
                "OWNER_PM"
            ).contains(role)) {

            forbidden();
        }

        UserEntity currentUser =
            projectService.getCurrentUser();

        IssueEntity issue =
            findIssue(projectId, issueId);

        Long columnId =
            issue.getColumn().getColumnId();

        issueRepository.delete(issue);

        issueRepository.flush();

        List<IssueEntity> issues =

            issueRepository

                .findByColumn_ColumnIdOrderByPositionAscIssueIdAsc(
                    columnId
                );

        for (int i = 0; i < issues.size(); i++) {

            issues.get(i).setPosition(i);
        }

        issueRepository.saveAll(issues);

        realtimeService.publishProjectEvent(
            "ISSUE_DELETED",
            projectId,
            issueId,
            currentUser.getUserId()
        );
    }
}