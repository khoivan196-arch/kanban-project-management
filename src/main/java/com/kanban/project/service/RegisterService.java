package com.kanban.project.service;

import com.kanban.project.dto.RegisterRequest;
import com.kanban.project.entity.UserEntity;
import com.kanban.project.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.dao.DataIntegrityViolationException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

@Service
public class RegisterService {

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;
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

    public RegisterService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            WorkspaceService workspaceService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.workspaceService = workspaceService;
    }

    @Transactional
    public void register(RegisterRequest request) {

        workspaceService.requireAdmin();

        String username = request.getUsername()
                .trim()
                .toLowerCase(Locale.ROOT);

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        String fullName = request.getFullName()
                .trim();

        String password = request.getPassword();

        String jobPosition = request.getJobPosition()
                .trim()
                .toUpperCase(Locale.ROOT);

        if (!email.matches(
                "^[a-z0-9._%+-]+@gmail\\.com$")) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Vui lòng sử dụng địa chỉ Gmail"
            );
        }

        if (userRepository.existsByUsername(username)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Username đã tồn tại"
            );
        }

        if (userRepository.existsByEmailIgnoreCase(email)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Email đã được sử dụng"
            );
        }

        if (!password.equals(
                request.getConfirmPassword())) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Mật khẩu xác nhận không khớp"
            );
        }

        if (password.getBytes(
                StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Mật khẩu vượt quá độ dài cho phép"
            );
        }

        if (!JOB_POSITIONS.contains(jobPosition)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Vị trí công việc không hợp lệ"
            );
        }

        UserEntity user = new UserEntity();

        user.setUsername(username);

        user.setEmail(email);

        user.setFullName(fullName);

        user.setPasswordHash(
            passwordEncoder.encode(password)
        );

        user.setSystemRole("USER");

        user.setJobPosition(jobPosition);

        user.setActive(false);

        try {

            userRepository.saveAndFlush(user);

        } catch (DataIntegrityViolationException exception) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Thông tin đăng ký bị trùng hoặc không hợp lệ"
            );
        }
    }
}