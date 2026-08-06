package edu.ptit.taskmanagement.task.infrastructure.repository;

import edu.ptit.taskmanagement.task.domain.entity.Task;
import edu.ptit.taskmanagement.task.domain.enums.TaskPriority;
import edu.ptit.taskmanagement.task.domain.enums.TaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long> {
    boolean existsByProjectIdAndAssigneeId(Long projectId, Long assigneeId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select task from Task task where task.id = :taskId")
    Optional<Task> findByIdForUpdate(@Param("taskId") Long taskId);

    @Query("""
            select task
            from Task task
            where task.project.id = :projectId
              and (:keyword is null
                   or lower(task.title) like lower(concat('%', :keyword, '%'))
                   or lower(coalesce(task.description, '')) like lower(concat('%', :keyword, '%')))
              and (:status is null or task.status = :status)
              and (:priority is null or task.priority = :priority)
            """)
    @EntityGraph(attributePaths = {"assignee", "assignee.user"})
    Page<Task> search(
            @Param("projectId") Long projectId,
            @Param("keyword") String keyword,
            @Param("status") TaskStatus status,
            @Param("priority") TaskPriority priority,
            Pageable pageable
    );

    Optional<Task> findByIdAndProjectId(Long taskId, Long projectId);

    void deleteAllByProjectId(Long projectId);
}
