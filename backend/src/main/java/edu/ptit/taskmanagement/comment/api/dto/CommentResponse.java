package edu.ptit.taskmanagement.comment.api.dto;

import java.time.Instant;
import java.util.List;

public record CommentResponse(
        Long id,
        Long taskId,
        Long authorId,
        String authorEmail,
        String content,
        boolean deleted,
        boolean canEdit,
        boolean canDelete,
        Instant createdAt,
        Instant updatedAt,
        List<CommentResponse> replies
) {
}
