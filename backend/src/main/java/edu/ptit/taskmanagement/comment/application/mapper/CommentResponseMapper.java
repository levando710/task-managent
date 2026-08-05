package edu.ptit.taskmanagement.comment.application.mapper;

import edu.ptit.taskmanagement.comment.api.dto.CommentResponse;
import edu.ptit.taskmanagement.comment.domain.entity.Comment;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CommentResponseMapper {
    public CommentResponse toResponse(
            Comment comment,
            List<CommentResponse> replies,
            boolean canEdit,
            boolean canDelete
    ) {
        return new CommentResponse(
                comment.getId(),
                comment.getTask().getId(),
                comment.getAuthor().getId(),
                comment.getAuthor().getEmail(),
                comment.isDeleted() ? null : comment.getContent(),
                comment.isDeleted(),
                canEdit,
                canDelete,
                comment.getCreatedAt(),
                comment.getUpdatedAt(),
                replies
        );
    }
}
