package com.trae.cli.service.impl;

import com.trae.cli.dto.TaskCreateDTO;
import com.trae.cli.dto.TaskUpdateDTO;
import com.trae.cli.entity.Task;
import com.trae.cli.entity.TaskStatus;
import com.trae.cli.exception.DuplicateTaskException;
import com.trae.cli.exception.PermissionDeniedException;
import com.trae.cli.exception.TaskNotFoundException;
import com.trae.cli.repository.TaskRepository;
import com.trae.cli.security.PermissionService;
import com.trae.cli.service.TaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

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

        validateTaskCreateDTO(dto);

        checkDuplicateTask(dto);

        Task task = Task.builder()
                .name(dto.getName().trim())
                .description(dto.getDescription() != null ? dto.getDescription().trim() : null)
                .command(dto.getCommand().trim())
                .status(TaskStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        Task savedTask = taskRepository.save(task);
        log.info("任务创建成功: 任务ID={}", savedTask.getId());

        return savedTask;
    }

    private void validateTaskCreateDTO(TaskCreateDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("任务数据不能为空");
        }

        if (!StringUtils.hasText(dto.getName())) {
            throw new IllegalArgumentException("任务名称不能为空");
        }

        if (!StringUtils.hasText(dto.getCommand())) {
            throw new IllegalArgumentException("命令不能为空");
        }

        if (dto.getName().trim().length() > 100) {
            throw new IllegalArgumentException("任务名称长度不能超过100个字符");
        }

        if (dto.getCommand().trim().length() > 2000) {
            throw new IllegalArgumentException("命令长度不能超过2000个字符");
        }

        if (dto.getDescription() != null && dto.getDescription().length() > 500) {
            throw new IllegalArgumentException("任务描述长度不能超过500个字符");
        }
    }

    private void checkDuplicateTask(TaskCreateDTO dto) {
        String name = dto.getName().trim();
        String command = dto.getCommand().trim();

        if (taskRepository.existsByName(name)) {
            log.warn("检测到重复任务名称: {}", name);
            throw new DuplicateTaskException(
                    "任务名称 '" + name + "' 已存在，请使用其他名称",
                    "name",
                    name
            );
        }

        if (taskRepository.existsByCommand(command)) {
            Task existingTask = taskRepository.findByCommand(command).orElse(null);
            if (existingTask != null && existingTask.getStatus() != TaskStatus.COMPLETED) {
                log.warn("检测到重复命令: 任务ID={}, 状态={}", existingTask.getId(), existingTask.getStatus());
                throw new DuplicateTaskException(
                        "相同命令的任务已存在（任务ID: " + existingTask.getId() +
                        "，状态: " + existingTask.getStatus() + "），" +
                        "请先完成或删除该任务后再创建新任务",
                        "command",
                        command
                );
            }
        }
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
