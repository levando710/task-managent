package edu.ptit.taskmanagement.comment.application.event;

public record TaskCommentedEvent(Long taskId, Long actorId, Long commentId) {
}
