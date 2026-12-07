package com.kanban.project.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "project_members",
    uniqueConstraints = {
        @UniqueConstraint(
            columnNames = {"project_id", "user_id"}
        )
    }
)
public class ProjectMemberEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "project_member_id")
    private Long projectMemberId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private ProjectEntity project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(
        name = "project_role",
        nullable = false,
        columnDefinition = "ENUM('OWNER_PM','TEAM_LEAD','MEMBER','VIEWER')"
    )
    private String projectRole = "MEMBER";

    @Column(
        name = "joined_at",
        nullable = false,
        updatable = false
    )
    private LocalDateTime joinedAt;

    public ProjectMemberEntity() {
    }

    @PrePersist
    protected void onCreate() {

        if (joinedAt == null) {
            joinedAt = LocalDateTime.now();
        }

        if (projectRole == null) {
            projectRole = "MEMBER";
        }
    }

    public Long getProjectMemberId() {
        return projectMemberId;
    }

    public void setProjectMemberId(Long projectMemberId) {
        this.projectMemberId = projectMemberId;
    }

    public ProjectEntity getProject() {
        return project;
    }

    public void setProject(ProjectEntity project) {
        this.project = project;
    }

    public UserEntity getUser() {
        return user;
    }

    public void setUser(UserEntity user) {
        this.user = user;
    }

    public String getProjectRole() {
        return projectRole;
    }

    public void setProjectRole(String projectRole) {
        this.projectRole = projectRole;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(LocalDateTime joinedAt) {
        this.joinedAt = joinedAt;
    }
}