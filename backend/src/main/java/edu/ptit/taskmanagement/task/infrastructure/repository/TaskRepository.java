package edu.ptit.taskmanagement.task.infrastructure.repository;

import edu.ptit.taskmanagement.task.domain.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long> {
    List<Task> findAllByProjectIdOrderByCreatedAtDescIdDesc(Long projectId);

    Optional<Task> findByIdAndProjectId(Long taskId, Long projectId);

    void deleteAllByProjectId(Long projectId);
}
