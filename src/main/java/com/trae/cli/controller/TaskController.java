package com.trae.cli.controller;

import com.trae.cli.common.Result;
import com.trae.cli.dto.TaskCreateDTO;
import com.trae.cli.dto.TaskUpdateDTO;
import com.trae.cli.entity.Task;
import com.trae.cli.entity.TaskStatus;
import com.trae.cli.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    @PostMapping
    public Result<Task> createTask(@Valid @RequestBody TaskCreateDTO dto) {
        Task task = taskService.createTask(dto);
        return Result.success(task, "任务创建成功");
    }

    @GetMapping("/{id}")
    public Result<Task> getTaskById(@PathVariable Long id) {
        Task task = taskService.getTaskById(id);
        return Result.success(task);
    }

    @GetMapping
    public Result<List<Task>> getAllTasks(
            @RequestParam(required = false) TaskStatus status) {
        List<Task> tasks;
        if (status != null) {
            tasks = taskService.getTasksByStatus(status);
        } else {
            tasks = taskService.getAllTasks();
        }
        return Result.success(tasks);
    }

    @PutMapping("/{id}")
    public Result<Task> updateTask(
            @PathVariable Long id,
            @Valid @RequestBody TaskUpdateDTO dto) {
        Task task = taskService.updateTask(id, dto);
        return Result.success(task, "任务更新成功");
    }

    @PatchMapping("/{id}/status")
    public Result<Task> updateTaskStatus(
            @PathVariable Long id,
            @RequestParam TaskStatus status) {
        Task task = taskService.updateTaskStatus(id, status);
        return Result.success(task, "任务状态更新成功");
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteTask(@PathVariable Long id) {
        taskService.deleteTask(id);
        return Result.success(null, "任务删除成功");
    }
}
