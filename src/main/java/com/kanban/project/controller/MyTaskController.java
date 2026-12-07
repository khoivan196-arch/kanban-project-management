package com.kanban.project.controller;

import com.kanban.project.dto.MyTaskResponse;
import com.kanban.project.service.MyTaskService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/my-tasks")
public class MyTaskController {

    private final MyTaskService myTaskService;

    public MyTaskController(
            MyTaskService myTaskService
    ) {

        this.myTaskService = myTaskService;
    }

    // =========================
    // DANH SÁCH CÔNG VIỆC
    // =========================

    @GetMapping
    public List<MyTaskResponse> getMyTasks() {

        return myTaskService.getMyTasks();
    }

    // =========================
    // THỐNG KÊ CÔNG VIỆC
    // =========================

    @GetMapping("/statistics")
    public Map<String, Object> getStatistics() {

        return myTaskService.getStatistics();
    }
}