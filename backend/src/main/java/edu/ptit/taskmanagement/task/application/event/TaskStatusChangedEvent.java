package edu.ptit.taskmanagement.task.application.event;

import edu.ptit.taskmanagement.task.domain.enums.TaskStatus;

public record TaskStatusChangedEvent(
        Long taskId,
        Long actorId,
        TaskStatus previousStatus,
        TaskStatus currentStatus
) {
}
