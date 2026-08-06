package edu.ptit.taskmanagement.task.api.dto;

import edu.ptit.taskmanagement.task.domain.enums.TaskPriority;
import edu.ptit.taskmanagement.task.domain.enums.TaskStatus;

import java.time.Instant;

public record TaskResponse(
        Long id,
        Long projectId,
        String title,
        String description,
        TaskStatus status,
        TaskPriority priority,
        Long assigneeId,
        String assigneeEmail,
        long watcherCount,
        boolean watchedByCurrentUser,
        Long version,
        Instant createdAt,
        Instant updatedAt
) {
}
