package edu.ptit.taskmanagement.task.api.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateTaskAssigneeRequest(
        Long assigneeId,

        @NotNull(message = "Task version is required")
        Long version
) {
}
