package edu.ptit.taskmanagement.task.application.mapper;

import edu.ptit.taskmanagement.task.api.dto.TaskResponse;
import edu.ptit.taskmanagement.task.domain.entity.Task;
import org.springframework.stereotype.Component;

@Component
public class TaskResponseMapper {
    public TaskResponse toResponse(Task task) {
        return new TaskResponse(
                task.getId(),
                task.getProject().getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getPriority(),
                task.getVersion(),
                task.getCreatedAt(),
                task.getUpdatedAt()
        );
    }
}
