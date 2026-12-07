package com.kanban.project.service;

import com.kanban.project.entity.UserEntity;
import com.kanban.project.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.NoSuchElementException;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserEntity get(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() ->
                    new NoSuchElementException(
                        "Khong tim thay tai khoan"));
    }

    public Optional<UserEntity> byUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public Optional<UserEntity> byEmail(String email) {

        if (email == null || email.isBlank()) {
            return Optional.empty();
        }

        return userRepository.findByEmailIgnoreCase(
                email.trim().toLowerCase(Locale.ROOT));
    }

    public boolean existsByUsername(String username) {
        return userRepository.existsByUsername(username);
    }

    public boolean existsByEmail(String email) {

        if (email == null || email.isBlank()) {
            return false;
        }

        return userRepository.existsByEmailIgnoreCase(
                email.trim().toLowerCase(Locale.ROOT));
    }

    public List<UserEntity> getAll() {
        return userRepository.findAll();
    }

    public List<UserEntity> getActiveUsers() {
        return userRepository.findByActive(true);
    }

    public List<UserEntity> getBySystemRole(String systemRole) {
        return userRepository.findBySystemRole(systemRole);
    }

    public List<UserEntity> getByJobPosition(String jobPosition) {
        return userRepository.findByJobPosition(jobPosition);
    }
}