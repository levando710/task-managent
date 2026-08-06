package edu.ptit.taskmanagement.task.infrastructure.repository;

import edu.ptit.taskmanagement.task.domain.entity.TaskWatcher;
import edu.ptit.taskmanagement.task.domain.entity.TaskWatcherId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface TaskWatcherRepository extends JpaRepository<TaskWatcher, TaskWatcherId> {
    boolean existsByTaskIdAndUserId(Long taskId, Long userId);

    long countByTaskId(Long taskId);

    void deleteByTaskIdAndUserId(Long taskId, Long userId);

    @Query("""
            select watcher.task.id as taskId, count(watcher) as watcherCount
            from TaskWatcher watcher
            where watcher.task.id in :taskIds
            group by watcher.task.id
            """)
    List<TaskWatcherCount> countByTaskIds(@Param("taskIds") Collection<Long> taskIds);

    @Query("""
            select watcher.task.id
            from TaskWatcher watcher
            where watcher.user.id = :userId and watcher.task.id in :taskIds
            """)
    List<Long> findWatchedTaskIds(
            @Param("userId") Long userId,
            @Param("taskIds") Collection<Long> taskIds
    );

    @Query("""
            select distinct watcher.user.id
            from TaskWatcher watcher, ProjectMember member
            where watcher.task.id = :taskId
              and member.project.id = watcher.task.project.id
              and member.user.id = watcher.user.id
            """)
    List<Long> findActiveWatcherUserIds(@Param("taskId") Long taskId);
}
