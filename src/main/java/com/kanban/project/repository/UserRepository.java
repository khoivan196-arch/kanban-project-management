package com.kanban.project.repository;

import com.kanban.project.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository
        extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByUsername(String username);

    Optional<UserEntity> findByEmailIgnoreCase(String email);

    boolean existsByUsername(String username);

    boolean existsByEmailIgnoreCase(String email);

    List<UserEntity> findBySystemRole(String systemRole);

    List<UserEntity> findByActive(Boolean active);

    List<UserEntity> findByJobPosition(String jobPosition);
}