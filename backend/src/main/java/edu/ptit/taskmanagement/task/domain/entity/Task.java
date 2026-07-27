package edu.ptit.taskmanagement.task.domain.entity;

import edu.ptit.taskmanagement.common.domain.entity.BaseTimeEntity;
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
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
        name = "tasks",
        indexes = {
                @Index(name = "idx_tasks_project_status_priority", columnList = "project_id, status, priority"),
                @Index(name = "idx_tasks_project_created", columnList = "project_id, created_at, id")
        }
)
public class Task extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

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
}
