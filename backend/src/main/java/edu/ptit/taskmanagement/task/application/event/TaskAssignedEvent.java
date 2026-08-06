package edu.ptit.taskmanagement.task.application.event;

public record TaskAssignedEvent(Long taskId, Long actorId, Long assigneeId) {
}
