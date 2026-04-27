package com.trae.cli.service.impl;

import com.trae.cli.dto.TaskCreateDTO;
import com.trae.cli.dto.TaskUpdateDTO;
import com.trae.cli.entity.Task;
import com.trae.cli.entity.TaskStatus;
import com.trae.cli.exception.TaskNotFoundException;
import com.trae.cli.repository.TaskRepository;
import com.trae.cli.service.TaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;

    @Override
    public Task createTask(TaskCreateDTO dto) {
        Task task = Task.builder()
                .name(dto.getName())
                .description(dto.getDescription())
                .command(dto.getCommand())
                .status(TaskStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        return taskRepository.save(task);
    }

    @Override
    public Task getTaskById(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
    }

    @Override
    public List<Task> getAllTasks() {
        return taskRepository.findAll();
    }

    @Override
    public List<Task> getTasksByStatus(TaskStatus status) {
        return taskRepository.findByStatus(status);
    }

    @Override
    public Task updateTask(Long id, TaskUpdateDTO dto) {
        Task existingTask = getTaskById(id);

        if (dto.getName() != null) {
            existingTask.setName(dto.getName());
        }
        if (dto.getDescription() != null) {
            existingTask.setDescription(dto.getDescription());
        }
        if (dto.getCommand() != null) {
            existingTask.setCommand(dto.getCommand());
        }
        if (dto.getStatus() != null) {
            existingTask.setStatus(dto.getStatus());
        }
        existingTask.setUpdatedAt(LocalDateTime.now());

        return taskRepository.save(existingTask);
    }

    @Override
    public Task updateTaskStatus(Long id, TaskStatus status) {
        Task existingTask = getTaskById(id);
        existingTask.setStatus(status);
        existingTask.setUpdatedAt(LocalDateTime.now());
        return taskRepository.save(existingTask);
    }

    @Override
    public void deleteTask(Long id) {
        if (!taskRepository.existsById(id)) {
            throw new TaskNotFoundException(id);
        }
        taskRepository.deleteById(id);
    }
}
