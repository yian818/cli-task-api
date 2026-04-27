package com.trae.cli.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskCreateDTO {

    @NotBlank(message = "任务名称不能为空")
    @Size(max = 100, message = "任务名称长度不能超过100个字符")
    private String name;

    @Size(max = 500, message = "任务描述长度不能超过500个字符")
    private String description;

    @NotBlank(message = "命令不能为空")
    @Size(max = 2000, message = "命令长度不能超过2000个字符")
    private String command;
}
