package com.kanban.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public class ProjectRequest {

    @NotNull(message = "Workspace không được để trống")
    private Long workspaceId;

    @NotBlank(message = "Mã dự án không được để trống")
    @Size(max = 20)
    @Pattern(
        regexp = "^[A-Za-z][A-Za-z0-9_-]{0,19}$",
        message = "Mã dự án không hợp lệ"
    )
    private String projectKey;

    @NotBlank(message = "Tên dự án không được để trống")
    @Size(max = 150)
    private String name;

    @Size(max = 2000)
    private String description;

    private String status = "PLANNING";

    private LocalDate startDate;

    private LocalDate endDate;

    public ProjectRequest() {
    }

    public Long getWorkspaceId() {
        return workspaceId;
    }

    public void setWorkspaceId(Long workspaceId) {
        this.workspaceId = workspaceId;
    }

    public String getProjectKey() {
        return projectKey;
    }

    public void setProjectKey(String projectKey) {
        this.projectKey = projectKey;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }
}