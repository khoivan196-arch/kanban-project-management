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
public class IssueCommentService {

    private final IssueCommentRepository commentRepository;

    private final IssueRepository issueRepository;

    private final ProjectMemberRepository memberRepository;

    private final ProjectService projectService;

    private final KanbanService kanbanService;

    private final RealtimeService realtimeService;

    private final NotificationService notificationService;

    private static final Set<String> WRITE_ROLES = Set.of(
        "ADMIN",
        "OWNER_PM",
        "TEAM_LEAD",
        "MEMBER"
    );

    public IssueCommentService(
        IssueCommentRepository commentRepository,
        IssueRepository issueRepository,
        ProjectMemberRepository memberRepository,
        ProjectService projectService,
        KanbanService kanbanService,
        RealtimeService realtimeService,
        NotificationService notificationService
    ) {

        this.commentRepository = commentRepository;

        this.issueRepository = issueRepository;

        this.memberRepository = memberRepository;

        this.projectService = projectService;

        this.kanbanService = kanbanService;

        this.realtimeService = realtimeService;

        this.notificationService = notificationService;
    }

    // =========================
    // KIỂM TRA CÔNG VIỆC
    // =========================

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

    // =========================
    // KIỂM TRA QUYỀN BÌNH LUẬN
    // =========================

    private String requireWrite(Long projectId) {

        String role =
            kanbanService.getEffectiveRole(projectId);

        if (!WRITE_ROLES.contains(role)) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Bạn không có quyền bình luận"
            );
        }

        return role;
    }

    // =========================
    // TÌM BÌNH LUẬN
    // =========================

    private IssueCommentEntity findComment(
        Long issueId,
        Long commentId
    ) {

        return commentRepository

            .findByCommentIdAndIssue_IssueId(
                commentId,
                issueId
            )

            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Không tìm thấy bình luận"
            ));
    }

    // =========================
    // KIỂM TRA NỘI DUNG
    // =========================

    private String validateContent(String content) {

        if (content == null

                || content.isBlank()

                || content.trim().length() > 5000) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Bình luận phải từ 1 đến 5000 ký tự"
            );
        }

        return content.trim();
    }

    // =========================
    // KIỂM TRA CHỦ BÌNH LUẬN
    // =========================

    private boolean isOwner(
        IssueCommentEntity comment
    ) {

        return Objects.equals(

            comment.getUser().getUserId(),

            projectService.getCurrentUser().getUserId()
        );
    }

    // =========================
    // CHUYỂN ĐỔI RESPONSE
    // =========================

    private Map<String, Object> toResponse(
        IssueCommentEntity comment,
        String role
    ) {

        boolean writable =
            WRITE_ROLES.contains(role);

        boolean owner =
            isOwner(comment);

        Map<String, Object> data =
            new LinkedHashMap<>();

        data.put(
            "commentId",
            comment.getCommentId()
        );

        data.put(
            "issueId",
            comment.getIssue().getIssueId()
        );

        data.put(
            "userId",
            comment.getUser().getUserId()
        );

        data.put(
            "fullName",
            comment.getUser().getFullName()
        );

        data.put(
            "content",
            comment.getContent()
        );

        data.put(
            "createdAt",
            comment.getCreatedAt()
        );

        data.put(
            "updatedAt",
            comment.getUpdatedAt()
        );

        data.put(
            "canEdit",
            writable && owner
        );

        data.put(
            "canDelete",

            writable && (

                owner

                || "ADMIN".equals(role)

                || "OWNER_PM".equals(role)
            )
        );

        return data;
    }

    // =========================
    // KIỂM TRA NGƯỜI NHẬN
    // =========================

    private boolean canReceiveNotification(
        Long projectId,
        UserEntity recipient
    ) {

        if (recipient == null

                || recipient.getUserId() == null

                || !Boolean.TRUE.equals(
                    recipient.getActive()
                )) {

            return false;
        }

        // ADMIN có quyền truy cập dự án

        if ("ADMIN".equals(
                recipient.getSystemRole()
            )) {

            return true;
        }

        // Người nhận phải thuộc dự án

        return memberRepository

            .findByProject_ProjectIdAndUser_UserId(
                projectId,
                recipient.getUserId()
            )

            .isPresent();
    }

    // =========================
    // THÊM NGƯỜI NHẬN
    // =========================

    private void addRecipient(
        Map<Long, UserEntity> recipients,
        UserEntity recipient,
        Long actorId,
        Long projectId
    ) {

        if (recipient == null) {

            return;
        }

        Long recipientId =
            recipient.getUserId();

        if (recipientId == null

                || Objects.equals(
                    recipientId,
                    actorId
                )

                || recipients.containsKey(
                    recipientId
                )) {

            return;
        }

        if (!canReceiveNotification(
                projectId,
                recipient
            )) {

            return;
        }

        recipients.put(
            recipientId,
            recipient
        );
    }

    // =========================
    // THÔNG BÁO BÌNH LUẬN MỚI
    // =========================

    private void notifyCommentCreated(
        IssueEntity issue,
        UserEntity actor
    ) {

        Long projectId =
            issue.getProject().getProjectId();

        Long actorId =
            actor.getUserId();

        Map<Long, UserEntity> recipients =
            new LinkedHashMap<>();

        // Người tạo công việc

        addRecipient(
            recipients,
            issue.getReporter(),
            actorId,
            projectId
        );

        // Người phụ trách công việc

        addRecipient(
            recipients,
            issue.getAssignee(),
            actorId,
            projectId
        );

        // Người kiểm tra công việc

        addRecipient(
            recipients,
            issue.getReviewer(),
            actorId,
            projectId
        );

        String content =

            actor.getFullName()

            + " đã bình luận trong công việc "

            + issue.getIssueKey()

            + ": "

            + issue.getTitle();

        // Tạo thông báo cho từng người nhận

        for (UserEntity recipient : recipients.values()) {

            notificationService.createNotification(
                recipient,
                issue,
                "COMMENT_CREATED",
                content,
                actorId
            );
        }
    }

    // =========================
    // LẤY DANH SÁCH BÌNH LUẬN
    // =========================

    public List<Map<String, Object>> getComments(
        Long projectId,
        Long issueId
    ) {

        requireIssue(
            projectId,
            issueId
        );

        String role =
            kanbanService.getEffectiveRole(projectId);

        return commentRepository

            .findByIssue_IssueIdOrderByCreatedAtAsc(
                issueId
            )

            .stream()

            .map(comment ->
                toResponse(comment, role)
            )

            .toList();
    }

    // =========================
    // TẠO BÌNH LUẬN
    // =========================

    @Transactional
    public Map<String, Object> create(
        Long projectId,
        Long issueId,
        String content
    ) {

        IssueEntity issue =
            requireIssue(projectId, issueId);

        String role =
            requireWrite(projectId);

        UserEntity currentUser =
            projectService.getCurrentUser();

        IssueCommentEntity comment =
            new IssueCommentEntity();

        comment.setIssue(issue);

        comment.setUser(currentUser);

        comment.setContent(
            validateContent(content)
        );

        // Lưu bình luận vào database

        commentRepository.saveAndFlush(comment);

        // Tạo thông báo cho người liên quan

        notifyCommentCreated(
            issue,
            currentUser
        );

        // Đồng bộ bình luận Real-time

        realtimeService.publishProjectEvent(
            "COMMENT_CREATED",
            projectId,
            issueId,
            currentUser.getUserId()
        );

        return toResponse(
            comment,
            role
        );
    }

    // =========================
    // CẬP NHẬT BÌNH LUẬN
    // =========================

    @Transactional
    public Map<String, Object> update(
        Long projectId,
        Long issueId,
        Long commentId,
        String content
    ) {

        requireIssue(
            projectId,
            issueId
        );

        String role =
            requireWrite(projectId);

        IssueCommentEntity comment =
            findComment(issueId, commentId);

        if (!isOwner(comment)) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Chỉ được sửa bình luận của mình"
            );
        }

        UserEntity currentUser =
            projectService.getCurrentUser();

        comment.setContent(
            validateContent(content)
        );

        commentRepository.saveAndFlush(comment);

        // Đồng bộ bình luận Real-time

        realtimeService.publishProjectEvent(
            "COMMENT_UPDATED",
            projectId,
            issueId,
            currentUser.getUserId()
        );

        return toResponse(
            comment,
            role
        );
    }

    // =========================
    // XÓA BÌNH LUẬN
    // =========================

    @Transactional
    public void delete(
        Long projectId,
        Long issueId,
        Long commentId
    ) {

        requireIssue(
            projectId,
            issueId
        );

        String role =
            requireWrite(projectId);

        IssueCommentEntity comment =
            findComment(issueId, commentId);

        if (!isOwner(comment)

                && !"ADMIN".equals(role)

                && !"OWNER_PM".equals(role)) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Bạn không có quyền xóa bình luận này"
            );
        }

        UserEntity currentUser =
            projectService.getCurrentUser();

        commentRepository.delete(comment);

        commentRepository.flush();

        // Đồng bộ bình luận Real-time

        realtimeService.publishProjectEvent(
            "COMMENT_DELETED",
            projectId,
            issueId,
            currentUser.getUserId()
        );
    }
}