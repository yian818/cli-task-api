package com.trae.cli.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Set;

@Slf4j
@Service
public class PermissionService {

    private static final Set<String> ADMIN_ROLES = Set.of("ADMIN", "SUPER_ADMIN");
    private static final Set<String> DELETE_PERMITTED_STATUSES = Set.of("PENDING", "FAILED");

    public boolean canDeleteTask(String userRole, String taskStatus) {
        log.debug("权限校验: 用户角色={}, 任务状态={}", userRole, taskStatus);

        if (ADMIN_ROLES.contains(userRole)) {
            log.debug("管理员权限，允许删除");
            return true;
        }

        if (DELETE_PERMITTED_STATUSES.contains(taskStatus)) {
            log.debug("任务状态允许普通用户删除");
            return true;
        }

        log.warn("权限不足: 用户角色={}, 任务状态={}", userRole, taskStatus);
        return false;
    }

    public boolean hasDeletePermission(String userRole) {
        return userRole != null && (ADMIN_ROLES.contains(userRole) || "USER".equals(userRole));
    }
}
