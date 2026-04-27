package com.trae.cli.service;

import com.trae.cli.dto.TaskCreateDTO;
import com.trae.cli.dto.TaskUpdateDTO;
import com.trae.cli.entity.Task;
import com.trae.cli.entity.TaskStatus;

import java.util.List;

public interface TaskService {
    Task createTask(TaskCreateDTO dto);
    Task getTaskById(Long id);
    List<Task> getAllTasks();
    List<Task> getTasksByStatus(TaskStatus status);
    Task updateTask(Long id, TaskUpdateDTO dto);
    Task updateTaskStatus(Long id, TaskStatus status);
    void deleteTask(Long id);
}
