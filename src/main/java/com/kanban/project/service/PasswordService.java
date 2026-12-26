package com.kanban.project.service;

import com.kanban.project.entity.UserEntity;
import com.kanban.project.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;

@Service
public class PasswordService {

    private final UserRepository userRepository;
    private final WorkspaceService workspaceService;
    private final PasswordEncoder passwordEncoder;

    public PasswordService(UserRepository userRepository,
                           WorkspaceService workspaceService,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.workspaceService = workspaceService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void resetPassword(Long userId, String newPassword, String confirmPassword) {
        workspaceService.requireAdmin();
        UserEntity target = userRepository.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy tài khoản"));
        if ("ADMIN".equals(target.getSystemRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Không được đặt lại mật khẩu tài khoản ADMIN");
        }
        validatePassword(newPassword, confirmPassword);
        savePassword(target, newPassword);
    }

    @Transactional
    public void changeOwnPassword(String currentPassword, String newPassword, String confirmPassword) {
        UserEntity user = workspaceService.getCurrentUser();
        validatePassword(newPassword, confirmPassword);
        if (currentPassword == null || currentPassword.isEmpty()
                || currentPassword.getBytes(StandardCharsets.UTF_8).length > 72
                || !passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mật khẩu hiện tại không đúng");
        }
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mật khẩu mới phải khác mật khẩu hiện tại");
        }
        savePassword(user, newPassword);
    }

    private void validatePassword(String password, String confirmPassword) {
        if (password == null || password.isBlank() || password.length() < 8
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mật khẩu cần ít nhất 8 ký tự và không quá 72 byte UTF-8");
        }
        if (!password.equals(confirmPassword)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mật khẩu xác nhận không khớp");
        }
    }

    private void savePassword(UserEntity user, String password) {
        user.setPasswordHash(passwordEncoder.encode(password));
        userRepository.saveAndFlush(user);
    }
}
