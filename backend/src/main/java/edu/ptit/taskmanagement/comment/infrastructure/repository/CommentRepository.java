package edu.ptit.taskmanagement.comment.infrastructure.repository;

import edu.ptit.taskmanagement.comment.domain.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {
    @Query("""
            select comment
            from Comment comment
            join fetch comment.author
            left join fetch comment.parentComment
            where comment.task.id = :taskId
            order by comment.createdAt asc, comment.id asc
            """)
    List<Comment> findThreadByTaskId(@Param("taskId") Long taskId);
}
