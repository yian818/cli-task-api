package com.trae.cli.controller;

import com.trae.cli.annotation.PreventDuplicateSubmit;
import com.trae.cli.common.Result;
import com.trae.cli.dto.TaskCreateDTO;
import com.trae.cli.dto.TaskUpdateDTO;
import com.trae.cli.entity.Task;
import com.trae.cli.entity.TaskStatus;
import com.trae.cli.service.TaskService;
import com.trae.cli.validation.ValidTaskId;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    @PostMapping
    @PreventDuplicateSubmit(interval = 2000, message = "请不要频繁创建任务，请等待2秒后再试")
    public Result<Task> createTask(@Valid @RequestBody TaskCreateDTO dto) {
        Task task = taskService.createTask(dto);
        return Result.success(task, "任务创建成功");
    }

    @GetMapping("/{id}")
    public Result<Task> getTaskById(@PathVariable @ValidTaskId Long id) {
        Task task = taskService.getTaskById(id);
        return Result.success(task, "任务查询成功");
    }

    @GetMapping
    public Result<List<Task>> getAllTasks(
            @RequestParam(required = false) TaskStatus status) {
        List<Task> tasks;
        if (status != null) {
            tasks = taskService.getTasksByStatus(status);
            return Result.success(tasks, "按状态查询任务成功，共" + tasks.size() + "个任务");
        } else {
            tasks = taskService.getAllTasks();
            return Result.success(tasks, "查询所有任务成功，共" + tasks.size() + "个任务");
        }
    }

    @PutMapping("/{id}")
    public Result<Task> updateTask(
            @PathVariable @ValidTaskId Long id,
            @Valid @RequestBody TaskUpdateDTO dto) {
        Task task = taskService.updateTask(id, dto);
        return Result.success(task, "任务更新成功");
    }

    @PatchMapping("/{id}/status")
    public Result<Task> updateTaskStatus(
            @PathVariable @ValidTaskId Long id,
            @RequestParam @NotNull(message = "状态不能为空") TaskStatus status) {
        Task task = taskService.updateTaskStatus(id, status);
        return Result.success(task, "任务状态更新成功");
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteTask(@PathVariable @ValidTaskId Long id) {
        taskService.deleteTask(id);
        return Result.success(null, "任务删除成功");
    }
}
