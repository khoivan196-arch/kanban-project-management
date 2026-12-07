package com.kanban.project.controller;

import com.kanban.project.dto.DashboardResponse;
import com.kanban.project.service.DashboardService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(
        DashboardService dashboardService
    ) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/projects")
    public List<Map<String, Object>> getProjects() {

        return dashboardService.getProjects();
    }

    @GetMapping("/{projectId}")
    public DashboardResponse getDashboard(
        @PathVariable("projectId") Long projectId
    ) {

        return dashboardService.getDashboard(
            projectId
        );
    }
}