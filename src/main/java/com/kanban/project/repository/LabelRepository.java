package com.kanban.project.repository;

import com.kanban.project.entity.LabelEntity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LabelRepository
        extends JpaRepository<LabelEntity, Long> {

    List<LabelEntity>
        findByProject_ProjectIdOrderByNameAsc(
            Long projectId
        );

    Optional<LabelEntity>
        findByLabelIdAndProject_ProjectId(
            Long labelId,
            Long projectId
        );

    boolean existsByProject_ProjectIdAndNameIgnoreCase(
        Long projectId,
        String name
    );

    boolean existsByProject_ProjectIdAndNameIgnoreCaseAndLabelIdNot(
        Long projectId,
        String name,
        Long labelId
    );
}