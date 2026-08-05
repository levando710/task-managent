package edu.ptit.taskmanagement.comment.api.dto;

import edu.ptit.taskmanagement.comment.domain.rule.CommentConstraints;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCommentRequest(
        @NotBlank(message = "Comment content is required")
        @Size(max = CommentConstraints.CONTENT_MAX_LENGTH, message = "Comment must not exceed 5000 characters")
        String content
) {
}
