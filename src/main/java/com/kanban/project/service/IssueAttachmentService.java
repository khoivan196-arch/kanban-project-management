package com.kanban.project.service;

import com.kanban.project.entity.*;
import com.kanban.project.repository.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class IssueAttachmentService {

    private final IssueAttachmentRepository attachmentRepository;

    private final IssueRepository issueRepository;

    private final ProjectMemberRepository memberRepository;

    private final ProjectService projectService;

    private final KanbanService kanbanService;

    private final RealtimeService realtimeService;

    private final NotificationService notificationService;

    private final Path uploadRoot;

    private static final long MAX_SIZE =
        10L * 1024 * 1024;

    private static final Set<String> ALLOWED_EXTENSIONS =
        Set.of(
            "pdf", "doc", "docx",
            "xls", "xlsx",
            "ppt", "pptx",
            "txt", "csv",
            "png", "jpg", "jpeg",
            "zip"
        );

    private static final Set<String> WRITE_ROLES =
        Set.of(
            "ADMIN",
            "OWNER_PM",
            "TEAM_LEAD",
            "MEMBER"
        );

    public IssueAttachmentService(
        IssueAttachmentRepository attachmentRepository,
        IssueRepository issueRepository,
        ProjectMemberRepository memberRepository,
        ProjectService projectService,
        KanbanService kanbanService,
        RealtimeService realtimeService,
        NotificationService notificationService,
        @Value("${app.upload-dir:uploads/issues}")
        String uploadDir
    ) {

        this.attachmentRepository = attachmentRepository;

        this.issueRepository = issueRepository;

        this.memberRepository = memberRepository;

        this.projectService = projectService;

        this.kanbanService = kanbanService;

        this.realtimeService = realtimeService;

        this.notificationService = notificationService;

        this.uploadRoot = Paths.get(uploadDir)
            .toAbsolutePath()
            .normalize();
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
    // KIỂM TRA QUYỀN GHI
    // =========================

    private String requireWrite(Long projectId) {

        String role =
            kanbanService.getEffectiveRole(projectId);

        if (!WRITE_ROLES.contains(role)) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Bạn không có quyền đính kèm tài liệu"
            );
        }

        return role;
    }

    // =========================
    // TÌM TÀI LIỆU
    // =========================

    private IssueAttachmentEntity findAttachment(
        Long issueId,
        Long attachmentId
    ) {

        return attachmentRepository

            .findByAttachmentIdAndIssue_IssueId(
                attachmentId,
                issueId
            )

            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Không tìm thấy tài liệu"
            ));
    }

    // =========================
    // KIỂM TRA ĐƯỜNG DẪN FILE
    // =========================

    private Path resolvePath(String storedName) {

        if (storedName == null

                || !storedName.matches(
                    "[a-f0-9-]{36}\\.[a-z0-9]+"
                )) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "File không tồn tại trên máy chủ"
            );
        }

        Path path = uploadRoot
            .resolve(storedName)
            .normalize();

        if (!path.startsWith(uploadRoot)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Đường dẫn file không hợp lệ"
            );
        }

        return path;
    }

    // =========================
    // KIỂM TRA QUYỀN XÓA
    // =========================

    private boolean canDelete(
        IssueAttachmentEntity attachment,
        String role
    ) {

        if (!WRITE_ROLES.contains(role)) {

            return false;
        }

        return "ADMIN".equals(role)

            || "OWNER_PM".equals(role)

            || Objects.equals(
                attachment.getUser().getUserId(),
                projectService.getCurrentUser().getUserId()
            );
    }

    // =========================
    // CHUYỂN DỮ LIỆU RESPONSE
    // =========================

    private Map<String, Object> toResponse(
        IssueAttachmentEntity attachment,
        String role
    ) {

        Map<String, Object> data =
            new LinkedHashMap<>();

        data.put(
            "attachmentId",
            attachment.getAttachmentId()
        );

        data.put(
            "fileName",
            attachment.getFileName()
        );

        data.put(
            "fileSize",
            attachment.getFileSize()
        );

        data.put(
            "fullName",
            attachment.getUser().getFullName()
        );

        data.put(
            "createdAt",
            attachment.getCreatedAt()
        );

        data.put(
            "canDelete",
            canDelete(attachment, role)
        );

        return data;
    }

    // =========================
    // XÓA FILE TRÊN MÁY CHỦ
    // =========================

    private void deleteQuietly(Path path) {

        try {

            Files.deleteIfExists(path);

        } catch (IOException exception) {

            System.err.println(
                "Không thể dọn file: " + path
            );
        }
    }

    // =========================
    // PHÁT SỰ KIỆN REALTIME
    // =========================

    private void publishEvent(
        String eventType,
        Long projectId,
        Long issueId,
        Long actorId
    ) {

        realtimeService.publishProjectEvent(
            eventType,
            projectId,
            issueId,
            actorId
        );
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

        if ("ADMIN".equals(
                recipient.getSystemRole()
            )) {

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
    // THÊM NGƯỜI NHẬN THÔNG BÁO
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
    // THÔNG BÁO TÀI LIỆU MỚI
    // =========================

    private void notifyAttachmentCreated(
        IssueEntity issue,
        UserEntity actor,
        String fileName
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

            + " đã đính kèm tài liệu "

            + fileName

            + " vào công việc "

            + issue.getIssueKey()

            + ": "

            + issue.getTitle();

        // Tạo thông báo cho từng người nhận

        for (UserEntity recipient : recipients.values()) {

            notificationService.createNotification(
                recipient,
                issue,
                "ATTACHMENT_CREATED",
                content,
                actorId
            );
        }
    }

    // =========================
    // LẤY DANH SÁCH TÀI LIỆU
    // =========================

    public List<Map<String, Object>> getAttachments(
        Long projectId,
        Long issueId
    ) {

        requireIssue(projectId, issueId);

        String role =
            kanbanService.getEffectiveRole(projectId);

        return attachmentRepository

            .findByIssue_IssueIdOrderByCreatedAtDesc(
                issueId
            )

            .stream()

            .map(attachment ->
                toResponse(attachment, role)
            )

            .toList();
    }

    // =========================
    // TẢI TÀI LIỆU LÊN
    // =========================

    @Transactional
    public Map<String, Object> upload(
        Long projectId,
        Long issueId,
        MultipartFile file
    ) {

        IssueEntity issue =
            requireIssue(projectId, issueId);

        String role =
            requireWrite(projectId);

        UserEntity currentUser =
            projectService.getCurrentUser();

        // Kiểm tra file rỗng

        if (file == null || file.isEmpty()) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Vui lòng chọn tài liệu"
            );
        }

        // Kiểm tra dung lượng file

        if (file.getSize() > MAX_SIZE) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Dung lượng file không được vượt quá 10 MB"
            );
        }

        String originalName =
            file.getOriginalFilename();

        if (originalName == null) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Tên file không hợp lệ"
            );
        }

        // Chuẩn hóa tên file

        originalName = originalName
            .replace('\\', '/');

        originalName = originalName.substring(
            originalName.lastIndexOf('/') + 1
        );

        if (originalName.isBlank()

                || originalName.length() > 255

                || originalName.chars()
                    .anyMatch(Character::isISOControl)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Tên file không hợp lệ"
            );
        }

        // Kiểm tra định dạng file

        int dotIndex =
            originalName.lastIndexOf('.');

        String extension = dotIndex < 0

            ? ""

            : originalName
                .substring(dotIndex + 1)
                .toLowerCase(Locale.ROOT);

        if (!ALLOWED_EXTENSIONS.contains(extension)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Định dạng file không được hỗ trợ"
            );
        }

        // Tạo tên file lưu trữ duy nhất

        String storedName =
            UUID.randomUUID() + "." + extension;

        Path target =
            resolvePath(storedName);

        // Lưu file trên máy chủ

        try {

            Files.createDirectories(uploadRoot);

            try (
                InputStream input =
                    file.getInputStream()
            ) {

                Files.copy(input, target);
            }

        } catch (FileAlreadyExistsException exception) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Tên file lưu trữ bị trùng, vui lòng thử lại"
            );

        } catch (IOException exception) {

            deleteQuietly(target);

            throw new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Không thể lưu tài liệu"
            );
        }

        // Xóa file nếu transaction rollback

        TransactionSynchronizationManager
            .registerSynchronization(

                new TransactionSynchronization() {

                    @Override
                    public void afterCompletion(int status) {

                        if (status == STATUS_ROLLED_BACK) {

                            deleteQuietly(target);
                        }
                    }
                }
            );

        // Lưu thông tin tài liệu vào database

        IssueAttachmentEntity attachment =
            new IssueAttachmentEntity();

        attachment.setIssue(issue);

        attachment.setUser(currentUser);

        attachment.setFileName(originalName);

        attachment.setFileUrl(storedName);

        attachment.setFileSize(file.getSize());

        attachmentRepository.saveAndFlush(attachment);

        // Tạo Notification cho người liên quan

        notifyAttachmentCreated(
            issue,
            currentUser,
            originalName
        );

        // Đồng bộ tài liệu Real-time

        publishEvent(
            "ATTACHMENT_CREATED",
            projectId,
            issueId,
            currentUser.getUserId()
        );

        return toResponse(
            attachment,
            role
        );
    }

    // =========================
    // TẢI TÀI LIỆU XUỐNG
    // =========================

    public ResponseEntity<Resource> download(
        Long projectId,
        Long issueId,
        Long attachmentId
    ) {

        requireIssue(
            projectId,
            issueId
        );

        IssueAttachmentEntity attachment =
            findAttachment(issueId, attachmentId);

        Path path = resolvePath(
            attachment.getFileUrl()
        );

        try {

            if (!Files.isRegularFile(
                    path,
                    LinkOption.NOFOLLOW_LINKS
                )) {

                throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "File không tồn tại trên máy chủ"
                );
            }

            Resource resource =
                new UrlResource(path.toUri());

            String disposition =

                ContentDisposition.attachment()

                    .filename(
                        attachment.getFileName(),
                        StandardCharsets.UTF_8
                    )

                    .build()

                    .toString();

            return ResponseEntity.ok()

                .contentType(
                    MediaType.APPLICATION_OCTET_STREAM
                )

                .contentLength(
                    Files.size(path)
                )

                .header(
                    HttpHeaders.CONTENT_DISPOSITION,
                    disposition
                )

                .header(
                    "X-Content-Type-Options",
                    "nosniff"
                )

                .header(
                    HttpHeaders.CACHE_CONTROL,
                    "no-store"
                )

                .body(resource);

        } catch (IOException exception) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Không thể đọc tài liệu"
            );
        }
    }

    // =========================
    // XÓA TÀI LIỆU
    // =========================

    @Transactional
    public void delete(
        Long projectId,
        Long issueId,
        Long attachmentId
    ) {

        requireIssue(
            projectId,
            issueId
        );

        String role =
            requireWrite(projectId);

        UserEntity currentUser =
            projectService.getCurrentUser();

        IssueAttachmentEntity attachment =
            findAttachment(issueId, attachmentId);

        // Kiểm tra quyền xóa tài liệu

        if (!canDelete(attachment, role)) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Bạn không có quyền xóa tài liệu này"
            );
        }

        String storedName =
            attachment.getFileUrl();

        // Xóa thông tin tài liệu trong database

        attachmentRepository.delete(attachment);

        attachmentRepository.flush();

        // Xóa file vật lý sau khi transaction commit

        if (storedName != null

                && storedName.matches(
                    "[a-f0-9-]{36}\\.[a-z0-9]+"
                )) {

            Path path =
                resolvePath(storedName);

            TransactionSynchronizationManager
                .registerSynchronization(

                    new TransactionSynchronization() {

                        @Override
                        public void afterCommit() {

                            deleteQuietly(path);
                        }
                    }
                );
        }

        // Đồng bộ tài liệu Real-time

        publishEvent(
            "ATTACHMENT_DELETED",
            projectId,
            issueId,
            currentUser.getUserId()
        );
    }
}