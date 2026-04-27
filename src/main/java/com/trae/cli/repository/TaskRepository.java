package com.trae.cli.repository;

import com.trae.cli.entity.Task;
import com.trae.cli.entity.TaskStatus;

import java.util.List;
import java.util.Optional;

public interface TaskRepository {
    Task save(Task task);
    Optional<Task> findById(Long id);
    List<Task> findAll();
    List<Task> findByStatus(TaskStatus status);
    void deleteById(Long id);
    boolean existsById(Long id);
    long count();

    Optional<Task> findByName(String name);
    Optional<Task> findByCommand(String command);
    boolean existsByName(String name);
    boolean existsByCommand(String command);
}
