package edu.ptit.taskmanagement.comment.domain.entity;

import edu.ptit.taskmanagement.comment.domain.rule.CommentConstraints;
import edu.ptit.taskmanagement.common.domain.entity.BaseTimeEntity;
import edu.ptit.taskmanagement.task.domain.entity.Task;
import edu.ptit.taskmanagement.user.domain.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
        name = "comments",
        indexes = @Index(
                name = "idx_comments_task_parent_created",
                columnList = "task_id, parent_comment_id, created_at, id"
        )
)
public class Comment extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Task task;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_comment_id")
    private Comment parentComment;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    public Comment(Task task, User author, Comment parentComment, String content) {
        this.task = task;
        this.author = author;
        this.parentComment = parentComment;
        this.content = content;
    }

    public boolean isReply() {
        return parentComment != null;
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }

    public void update(String content) {
        this.content = content;
    }

    public void softDelete() {
        this.deletedAt = Instant.now();
    }
}
