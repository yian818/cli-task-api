package com.trae.cli.service.impl;

import com.trae.cli.dto.TaskCreateDTO;
import com.trae.cli.dto.TaskUpdateDTO;
import com.trae.cli.entity.Task;
import com.trae.cli.entity.TaskStatus;
import com.trae.cli.exception.PermissionDeniedException;
import com.trae.cli.exception.TaskNotFoundException;
import com.trae.cli.repository.TaskRepository;
import com.trae.cli.security.PermissionService;
import com.trae.cli.service.TaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;
    private final PermissionService permissionService;

    @Override
    public Task createTask(TaskCreateDTO dto) {
        log.info("创建任务: 任务名称={}, 命令={}", dto.getName(), maskSensitiveInfo(dto.getCommand()));

        Task task = Task.builder()
                .name(dto.getName())
                .description(dto.getDescription())
                .command(dto.getCommand())
                .status(TaskStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        Task savedTask = taskRepository.save(task);
        log.info("任务创建成功: 任务ID={}", savedTask.getId());

        return savedTask;
    }

    @Override
    public Task getTaskById(Long id) {
        log.debug("查询任务: 任务ID={}", id);
        return taskRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("查询任务失败: 任务不存在，任务ID={}", id);
                    return new TaskNotFoundException(id);
                });
    }

    @Override
    public List<Task> getAllTasks() {
        log.debug("查询所有任务");
        List<Task> tasks = taskRepository.findAll();
        log.debug("查询所有任务完成: 共{}个任务", tasks.size());
        return tasks;
    }

    @Override
    public List<Task> getTasksByStatus(TaskStatus status) {
        log.debug("按状态查询任务: 状态={}", status);
        List<Task> tasks = taskRepository.findByStatus(status);
        log.debug("按状态查询任务完成: 状态={}, 共{}个任务", status, tasks.size());
        return tasks;
    }

    @Override
    public Task updateTask(Long id, TaskUpdateDTO dto) {
        log.info("更新任务: 任务ID={}", id);

        Task existingTask = getTaskById(id);

        boolean updated = false;
        if (dto.getName() != null && !dto.getName().equals(existingTask.getName())) {
            log.info("更新任务名称: 任务ID={}, 旧名称={}, 新名称={}",
                    id, existingTask.getName(), dto.getName());
            existingTask.setName(dto.getName());
            updated = true;
        }
        if (dto.getDescription() != null && !dto.getDescription().equals(existingTask.getDescription())) {
            log.info("更新任务描述: 任务ID={}", id);
            existingTask.setDescription(dto.getDescription());
            updated = true;
        }
        if (dto.getCommand() != null && !dto.getCommand().equals(existingTask.getCommand())) {
            log.info("更新任务命令: 任务ID={}", id);
            existingTask.setCommand(dto.getCommand());
            updated = true;
        }
        if (dto.getStatus() != null && dto.getStatus() != existingTask.getStatus()) {
            log.info("更新任务状态: 任务ID={}, 旧状态={}, 新状态={}",
                    id, existingTask.getStatus(), dto.getStatus());
            existingTask.setStatus(dto.getStatus());
            updated = true;
        }

        if (updated) {
            existingTask.setUpdatedAt(LocalDateTime.now());
            Task savedTask = taskRepository.save(existingTask);
            log.info("任务更新成功: 任务ID={}", id);
            return savedTask;
        } else {
            log.debug("任务无变化: 任务ID={}", id);
            return existingTask;
        }
    }

    @Override
    public Task updateTaskStatus(Long id, TaskStatus status) {
        log.info("更新任务状态: 任务ID={}, 目标状态={}", id, status);

        Task existingTask = getTaskById(id);

        if (existingTask.getStatus() == status) {
            log.debug("任务状态无需更新: 任务ID={}, 当前状态={}", id, status);
            return existingTask;
        }

        log.info("任务状态变更: 任务ID={}, {} -> {}", id, existingTask.getStatus(), status);
        existingTask.setStatus(status);
        existingTask.setUpdatedAt(LocalDateTime.now());

        Task savedTask = taskRepository.save(existingTask);
        log.info("任务状态更新成功: 任务ID={}, 新状态={}", id, status);

        return savedTask;
    }

    @Override
    public void deleteTask(Long id) {
        log.info("删除任务: 任务ID={}", id);

        Task task = taskRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("删除任务失败: 任务不存在，任务ID={}", id);
                    return new TaskNotFoundException(id);
                });

        String userRole = "USER";
        if (!permissionService.canDeleteTask(userRole, task.getStatus().name())) {
            log.warn("删除任务被拒绝: 任务ID={}, 任务状态={}, 用户角色={}",
                    id, task.getStatus(), userRole);
            throw new PermissionDeniedException(
                    "无法删除状态为 " + task.getStatus() + " 的任务。" +
                    "只有管理员可以删除运行中的任务，普通用户只能删除 PENDING 或 FAILED 状态的任务。"
            );
        }

        taskRepository.deleteById(id);
        log.info("任务删除成功: 任务ID={}", id);
    }

    private String maskSensitiveInfo(String command) {
        if (command == null) {
            return null;
        }
        return command.replaceAll("password=\\S+", "password=***")
                .replaceAll("pwd=\\S+", "pwd=***")
                .replaceAll("token=\\S+", "token=***")
                .replaceAll("secret=\\S+", "secret=***");
    }
}
