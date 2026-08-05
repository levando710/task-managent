package edu.ptit.taskmanagement.task.api.dto;

import edu.ptit.taskmanagement.task.domain.enums.TaskPriority;
import edu.ptit.taskmanagement.task.domain.rule.TaskConstraints;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateTaskRequest(
        @NotBlank(message = "Task title is required")
        @Size(max = TaskConstraints.TITLE_MAX_LENGTH, message = "Task title must not exceed 255 characters")
        String title,

        @Size(max = TaskConstraints.DESCRIPTION_MAX_LENGTH, message = "Task description must not exceed 5000 characters")
        String description,

        @NotNull(message = "Task priority is required")
        TaskPriority priority,

        @NotNull(message = "Task version is required")
        Long version
) {
}
