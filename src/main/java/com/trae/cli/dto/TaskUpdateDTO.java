package com.trae.cli.dto;

import com.trae.cli.entity.TaskStatus;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskUpdateDTO {

    @Size(max = 100, message = "任务名称长度不能超过100个字符")
    private String name;

    @Size(max = 500, message = "任务描述长度不能超过500个字符")
    private String description;

    @Size(max = 2000, message = "命令长度不能超过2000个字符")
    private String command;

    private TaskStatus status;
}
