package edu.ptit.taskmanagement.task.application.service;

import edu.ptit.taskmanagement.common.api.dto.PageResponse;
import edu.ptit.taskmanagement.common.exception.ConflictException;
import edu.ptit.taskmanagement.common.exception.NotFoundException;
import edu.ptit.taskmanagement.common.exception.UnprocessableEntityException;
import edu.ptit.taskmanagement.member.application.service.ProjectPermissionService;
import edu.ptit.taskmanagement.member.domain.entity.ProjectMember;
import edu.ptit.taskmanagement.member.domain.enums.ProjectRole;
import edu.ptit.taskmanagement.task.api.dto.CreateTaskRequest;
import edu.ptit.taskmanagement.task.api.dto.TaskResponse;
import edu.ptit.taskmanagement.task.api.dto.UpdateTaskRequest;
import edu.ptit.taskmanagement.task.api.dto.UpdateTaskStatusRequest;
import edu.ptit.taskmanagement.task.application.mapper.TaskResponseMapper;
import edu.ptit.taskmanagement.task.domain.entity.Task;
import edu.ptit.taskmanagement.task.domain.enums.TaskPriority;
import edu.ptit.taskmanagement.task.domain.enums.TaskStatus;
import edu.ptit.taskmanagement.task.infrastructure.repository.TaskRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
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
    public PageResponse<TaskResponse> findAll(
            Long projectId,
            Long userId,
            String keyword,
            TaskStatus status,
            TaskPriority priority,
            int page,
            int size
    ) {
        projectPermissionService.requireMember(projectId, userId);
        PageRequest pageRequest = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))
        );
        Page<TaskResponse> result = taskRepository.search(
                projectId,
                normalizeKeyword(keyword),
                status,
                priority,
                pageRequest
        ).map(taskResponseMapper::toResponse);
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public TaskResponse findById(Long taskId, Long userId) {
        Task task = requireTask(taskId);
        requireMember(task, userId);
        return taskResponseMapper.toResponse(task);
    }

    @Transactional
    public TaskResponse update(Long taskId, Long userId, UpdateTaskRequest request) {
        Task task = requireTask(taskId);
        requireWriteRole(task, userId);
        requireCurrentVersion(task, request.version());
        task.update(
                request.title().trim(),
                normalizeDescription(request.description()),
                request.priority()
        );
        return taskResponseMapper.toResponse(taskRepository.saveAndFlush(task));
    }

    @Transactional
    public TaskResponse updateStatus(Long taskId, Long userId, UpdateTaskStatusRequest request) {
        Task task = requireTask(taskId);
        requireWriteRole(task, userId);
        requireCurrentVersion(task, request.version());
        if (task.getStatus() == request.status()) {
            return taskResponseMapper.toResponse(task);
        }
        Set<TaskStatus> allowedTransitions = task.allowedTransitions();
        if (!task.transitionTo(request.status())) {
            throw new UnprocessableEntityException(
                    "INVALID_TASK_STATUS_TRANSITION",
                    "Task cannot transition from %s to %s".formatted(task.getStatus(), request.status()),
                    Map.of("allowedTransitions", allowedTransitions)
            );
        }
        return taskResponseMapper.toResponse(taskRepository.saveAndFlush(task));
    }

    @Transactional
    public void delete(Long taskId, Long userId) {
        Task task = requireTask(taskId);
        requireWriteRole(task, userId);
        taskRepository.delete(task);
    }

    private Task requireTask(Long taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new NotFoundException("TASK_NOT_FOUND", "Task not found"));
    }

    private void requireMember(Task task, Long userId) {
        // Kiểm tra membership trước khi trả dữ liệu để ngăn truy cập Task bằng cách đoán ID.
        projectPermissionService.requireMember(task.getProject().getId(), userId);
    }

    private void requireWriteRole(Task task, Long userId) {
        projectPermissionService.requireRole(task.getProject().getId(), userId, WRITE_ROLES);
    }

    private void requireCurrentVersion(Task task, Long expectedVersion) {
        if (expectedVersion == null || !task.getVersion().equals(expectedVersion)) {
            throw new ConflictException(
                    "TASK_CONCURRENTLY_MODIFIED",
                    "Task was updated by another request; reload it before saving"
            );
        }
    }

    private String normalizeDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        return description.trim();
    }

    private String normalizeKeyword(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        return keyword.trim();
    }
}
