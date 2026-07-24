package edu.ptit.taskmanagement.task.application.service;

import edu.ptit.taskmanagement.common.exception.NotFoundException;
import edu.ptit.taskmanagement.member.application.service.ProjectPermissionService;
import edu.ptit.taskmanagement.member.domain.entity.ProjectMember;
import edu.ptit.taskmanagement.member.domain.enums.ProjectRole;
import edu.ptit.taskmanagement.task.api.dto.CreateTaskRequest;
import edu.ptit.taskmanagement.task.api.dto.TaskResponse;
import edu.ptit.taskmanagement.task.application.mapper.TaskResponseMapper;
import edu.ptit.taskmanagement.task.domain.entity.Task;
import edu.ptit.taskmanagement.task.infrastructure.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class TaskService {
    private static final Set<ProjectRole> WRITE_ROLES = Set.of(ProjectRole.OWNER, ProjectRole.EDITOR);

    private final TaskRepository taskRepository;
    private final TaskResponseMapper taskResponseMapper;
    private final ProjectPermissionService projectPermissionService;

    public TaskService(
            TaskRepository taskRepository,
            TaskResponseMapper taskResponseMapper,
            ProjectPermissionService projectPermissionService
    ) {
        this.taskRepository = taskRepository;
        this.taskResponseMapper = taskResponseMapper;
        this.projectPermissionService = projectPermissionService;
    }

    @Transactional
    public TaskResponse create(Long projectId, Long userId, CreateTaskRequest request) {
        ProjectMember member = projectPermissionService.requireRole(projectId, userId, WRITE_ROLES);
        Task task = new Task(
                member.getProject(),
                request.title().trim(),
                normalizeDescription(request.description()),
                request.priority()
        );
        return taskResponseMapper.toResponse(taskRepository.save(task));
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> findAll(Long projectId, Long userId) {
        projectPermissionService.requireMember(projectId, userId);
        return taskRepository.findAllByProjectIdOrderByCreatedAtDescIdDesc(projectId).stream()
                .map(taskResponseMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TaskResponse findById(Long taskId, Long userId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new NotFoundException("TASK_NOT_FOUND", "Task not found"));

        // Kiểm tra membership trước khi trả dữ liệu để ngăn truy cập Task bằng cách đoán ID.
        projectPermissionService.requireMember(task.getProject().getId(), userId);
        return taskResponseMapper.toResponse(task);
    }

    private String normalizeDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        return description.trim();
    }
}
