package edu.ptit.taskmanagement.task.api.dto;

import edu.ptit.taskmanagement.task.domain.enums.TaskStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateTaskStatusRequest(
        @NotNull(message = "Task status is required")
        TaskStatus status,

        @NotNull(message = "Task version is required")
        Long version
) {
}
