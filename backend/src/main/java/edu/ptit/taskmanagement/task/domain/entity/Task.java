package edu.ptit.taskmanagement.task.domain.entity;

import edu.ptit.taskmanagement.common.domain.entity.BaseTimeEntity;
import edu.ptit.taskmanagement.member.domain.entity.ProjectMember;
import edu.ptit.taskmanagement.project.domain.entity.Project;
import edu.ptit.taskmanagement.task.domain.enums.TaskPriority;
import edu.ptit.taskmanagement.task.domain.enums.TaskStatus;
import edu.ptit.taskmanagement.task.domain.rule.TaskConstraints;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinColumns;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Set;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
        name = "tasks",
        indexes = {
                @Index(name = "idx_tasks_project_status_priority", columnList = "project_id, status, priority"),
                @Index(name = "idx_tasks_project_created", columnList = "project_id, created_at, id"),
                @Index(name = "idx_tasks_project_assignee", columnList = "project_id, assignee_id")
        }
)
public class Task extends BaseTimeEntity {
    private static final Set<TaskStatus> TODO_TRANSITIONS = Set.of(TaskStatus.IN_PROGRESS);
    private static final Set<TaskStatus> IN_PROGRESS_TRANSITIONS = Set.of(TaskStatus.TODO, TaskStatus.DONE);
    private static final Set<TaskStatus> DONE_TRANSITIONS = Set.of(TaskStatus.IN_PROGRESS);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(name = "assignee_id")
    private Long assigneeId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumns({
            @JoinColumn(
                    name = "project_id",
                    referencedColumnName = "project_id",
                    insertable = false,
                    updatable = false
            ),
            @JoinColumn(
                    name = "assignee_id",
                    referencedColumnName = "user_id",
                    insertable = false,
                    updatable = false
            )
    })
    private ProjectMember assignee;

    @Column(nullable = false, length = TaskConstraints.TITLE_MAX_LENGTH)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TaskStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TaskPriority priority;

    @Version
    @Column(nullable = false)
    private Long version;

    public Task(Project project, String title, String description, TaskPriority priority) {
        this.project = project;
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.status = TaskStatus.TODO;
    }

    public void update(String title, String description, TaskPriority priority) {
        this.title = title;
        this.description = description;
        this.priority = priority;
    }

    public void assignTo(ProjectMember assignee) {
        this.assigneeId = assignee == null ? null : assignee.getUser().getId();
    }

    private boolean canTransitionTo(TaskStatus nextStatus) {
        return status == nextStatus || allowedTransitions().contains(nextStatus);
    }

    public Set<TaskStatus> allowedTransitions() {
        return switch (status) {
            case TODO -> TODO_TRANSITIONS;
            case IN_PROGRESS -> IN_PROGRESS_TRANSITIONS;
            case DONE -> DONE_TRANSITIONS;
        };
    }

    public boolean transitionTo(TaskStatus nextStatus) {
        if (!canTransitionTo(nextStatus)) {
            return false;
        }
        this.status = nextStatus;
        return true;
    }
}
