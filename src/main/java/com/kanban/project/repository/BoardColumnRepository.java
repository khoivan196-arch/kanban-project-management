package com.kanban.project.repository;

import com.kanban.project.entity.BoardColumnEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BoardColumnRepository
        extends JpaRepository<BoardColumnEntity, Long> {

    List<BoardColumnEntity>
        findByProject_ProjectIdOrderByPositionAsc(
            Long projectId
        );

    Optional<BoardColumnEntity>
        findByColumnIdAndProject_ProjectId(
            Long columnId,
            Long projectId
        );

    Optional<BoardColumnEntity>
        findFirstByProject_ProjectIdAndStatusCategoryOrderByPositionAsc(
            Long projectId,
            String statusCategory
        );

    boolean existsByProject_ProjectIdAndNameIgnoreCaseAndColumnIdNot(
        Long projectId,
        String name,
        Long columnId
    );
}