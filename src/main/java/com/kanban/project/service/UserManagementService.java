package com.kanban.project.service;

import com.kanban.project.dto.UserResponse;
import com.kanban.project.dto.UserUpdateRequest;
import com.kanban.project.entity.UserEntity;
import com.kanban.project.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class UserManagementService {

    private final UserRepository userRepository;
    private final WorkspaceService workspaceService;

    private static final Set<String> JOB_POSITIONS = Set.of(
        "PM",
        "DEV",
        "TESTER",
        "QA",
        "QC",
        "BA",
        "UI_UX",
        "DEVOPS",
        "DBA",
        "CLIENT"
    );

    public UserManagementService(
            UserRepository userRepository,
            WorkspaceService workspaceService) {

        this.userRepository = userRepository;
        this.workspaceService = workspaceService;
    }

    private UserEntity findUser(Long userId) {

        return userRepository.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Không tìm thấy tài khoản"
            ));
    }

    private void protectAdmin(UserEntity user) {

        if ("ADMIN".equals(user.getSystemRole())) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Không được thay đổi tài khoản ADMIN"
            );
        }
    }

    private UserResponse toResponse(UserEntity user) {

        return new UserResponse(
            user.getUserId(),
            user.getUsername(),
            user.getEmail(),
            user.getFullName(),
            user.getSystemRole(),
            user.getJobPosition(),
            user.getAvatarUrl(),
            user.getActive(),
            user.getCreatedAt()
        );
    }

    public List<UserResponse> getAll() {

        workspaceService.requireAdmin();

        return userRepository.findAll()
            .stream()
            .map(this::toResponse)
            .toList();
    }

    public UserResponse getById(Long userId) {

        workspaceService.requireAdmin();

        return toResponse(findUser(userId));
    }

    public List<UserResponse> search(
            String keyword,
            String jobPosition,
            Boolean active) {

        workspaceService.requireAdmin();

        String search = keyword == null
            ? ""
            : keyword.trim().toLowerCase(Locale.ROOT);

        return userRepository.findAll()
            .stream()

            .filter(user ->

                search.isEmpty()

                || contains(user.getFullName(), search)

                || contains(user.getUsername(), search)

                || contains(user.getEmail(), search)

            )

            .filter(user ->

                jobPosition == null

                || jobPosition.isBlank()

                || jobPosition.equalsIgnoreCase(
                    user.getJobPosition()
                )

            )

            .filter(user ->

                active == null

                || active.equals(user.getActive())

            )

            .map(this::toResponse)

            .toList();
    }

    private boolean contains(
            String value,
            String keyword) {

        return value != null
            && value.toLowerCase(Locale.ROOT)
                .contains(keyword);
    }

    @Transactional
    public UserResponse update(
            Long userId,
            UserUpdateRequest request) {

        workspaceService.requireAdmin();

        UserEntity user = findUser(userId);

        protectAdmin(user);

        String position = request.getJobPosition()
            .trim()
            .toUpperCase(Locale.ROOT);

        if (!JOB_POSITIONS.contains(position)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Vị trí công việc không hợp lệ"
            );
        }

        if (!position.equals(user.getJobPosition())
                && ("CLIENT".equals(position)
                || "CLIENT".equals(user.getJobPosition()))) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Cần kiểm tra lại quyền dự án trước khi chuyển đổi CLIENT"
            );
        }

        user.setFullName(
            request.getFullName().trim()
        );

        user.setJobPosition(position);

        return toResponse(
            userRepository.save(user)
        );
    }

    @Transactional
    public UserResponse activate(Long userId) {

        workspaceService.requireAdmin();

        UserEntity user = findUser(userId);

        protectAdmin(user);

        user.setActive(true);

        return toResponse(
            userRepository.save(user)
        );
    }

    @Transactional
    public UserResponse deactivate(Long userId) {

        workspaceService.requireAdmin();

        UserEntity user = findUser(userId);

        protectAdmin(user);

        user.setActive(false);

        return toResponse(
            userRepository.save(user)
        );
    }
}