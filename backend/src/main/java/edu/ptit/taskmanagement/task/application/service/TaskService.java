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
import edu.ptit.taskmanagement.task.api.dto.UpdateTaskAssigneeRequest;
import edu.ptit.taskmanagement.task.api.dto.UpdateTaskRequest;
import edu.ptit.taskmanagement.task.api.dto.UpdateTaskStatusRequest;
import edu.ptit.taskmanagement.task.application.event.TaskAssignedEvent;
import edu.ptit.taskmanagement.task.application.event.TaskStatusChangedEvent;
import edu.ptit.taskmanagement.task.application.mapper.TaskResponseMapper;
import edu.ptit.taskmanagement.task.application.port.TaskAttachmentCleanup;
import edu.ptit.taskmanagement.task.domain.entity.Task;
import edu.ptit.taskmanagement.task.domain.entity.TaskWatcher;
import edu.ptit.taskmanagement.task.domain.enums.TaskPriority;
import edu.ptit.taskmanagement.task.domain.enums.TaskStatus;
import edu.ptit.taskmanagement.task.infrastructure.repository.TaskRepository;
import edu.ptit.taskmanagement.task.infrastructure.repository.TaskWatcherCount;
import edu.ptit.taskmanagement.task.infrastructure.repository.TaskWatcherRepository;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TaskService {
    private static final Set<ProjectRole> WRITE_ROLES = Set.of(ProjectRole.OWNER, ProjectRole.EDITOR);

    private final TaskRepository taskRepository;
    private final TaskResponseMapper taskResponseMapper;
    private final ProjectPermissionService projectPermissionService;
    private final TaskWatcherRepository taskWatcherRepository;
    private final EntityManager entityManager;
    private final TaskAttachmentCleanup attachmentCleanup;
    private final ApplicationEventPublisher eventPublisher;

    public TaskService(
            TaskRepository taskRepository,
            TaskResponseMapper taskResponseMapper,
            ProjectPermissionService projectPermissionService,
            TaskWatcherRepository taskWatcherRepository,
            EntityManager entityManager,
            TaskAttachmentCleanup attachmentCleanup,
            ApplicationEventPublisher eventPublisher
    ) {
        this.taskRepository = taskRepository;
        this.taskResponseMapper = taskResponseMapper;
        this.projectPermissionService = projectPermissionService;
        this.taskWatcherRepository = taskWatcherRepository;
        this.entityManager = entityManager;
        this.attachmentCleanup = attachmentCleanup;
        this.eventPublisher = eventPublisher;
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
        return taskResponseMapper.toResponse(taskRepository.save(task), 0, false);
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
        Page<Task> tasks = taskRepository.search(
                projectId,
                normalizeKeyword(keyword),
                status,
                priority,
                pageRequest
        );
        if (tasks.isEmpty()) {
            return PageResponse.from(tasks.map(task -> taskResponseMapper.toResponse(task, 0, false)));
        }
        List<Long> taskIds = tasks.getContent().stream().map(Task::getId).toList();
        Map<Long, Long> watcherCounts = taskWatcherRepository.countByTaskIds(taskIds).stream()
                .collect(Collectors.toMap(TaskWatcherCount::getTaskId, TaskWatcherCount::getWatcherCount));
        Set<Long> watchedTaskIds = Set.copyOf(taskWatcherRepository.findWatchedTaskIds(userId, taskIds));
        Page<TaskResponse> result = tasks.map(task -> taskResponseMapper.toResponse(
                task,
                watcherCounts.getOrDefault(task.getId(), 0L),
                watchedTaskIds.contains(task.getId())
        ));
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public TaskResponse findById(Long taskId, Long userId) {
        Task task = requireTask(taskId);
        requireMember(task, userId);
        return toResponse(task, userId);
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
        return toResponse(taskRepository.saveAndFlush(task), userId);
    }

    @Transactional
    public TaskResponse updateStatus(Long taskId, Long userId, UpdateTaskStatusRequest request) {
        Task task = requireTask(taskId);
        requireWriteRole(task, userId);
        requireCurrentVersion(task, request.version());
        if (task.getStatus() == request.status()) {
            return toResponse(task, userId);
        }
        TaskStatus previousStatus = task.getStatus();
        Set<TaskStatus> allowedTransitions = task.allowedTransitions();
        if (!task.transitionTo(request.status())) {
            throw new UnprocessableEntityException(
                    "INVALID_TASK_STATUS_TRANSITION",
                    "Task cannot transition from %s to %s".formatted(task.getStatus(), request.status()),
                    Map.of("allowedTransitions", allowedTransitions)
            );
        }
        taskRepository.saveAndFlush(task);
        eventPublisher.publishEvent(new TaskStatusChangedEvent(taskId, userId, previousStatus, task.getStatus()));
        return toResponse(task, userId);
    }

    @Transactional
    public TaskResponse updateAssignee(Long taskId, Long userId, UpdateTaskAssigneeRequest request) {
        Task task = requireTask(taskId);
        requireWriteRole(task, userId);
        requireCurrentVersion(task, request.version());
        Long previousAssigneeId = task.getAssigneeId();
        ProjectMember assignee = request.assigneeId() == null
                ? null
                : projectPermissionService.requireMember(task.getProject().getId(), request.assigneeId());
        task.assignTo(assignee);
        taskRepository.saveAndFlush(task);
        entityManager.refresh(task);
        if (request.assigneeId() != null && !request.assigneeId().equals(previousAssigneeId)) {
            eventPublisher.publishEvent(new TaskAssignedEvent(taskId, userId, request.assigneeId()));
        }
        return toResponse(task, userId);
    }

    @Transactional
    public void watch(Long taskId, Long userId) {
        Task task = requireTask(taskId);
        ProjectMember member = projectPermissionService.requireMember(task.getProject().getId(), userId);
        if (!taskWatcherRepository.existsByTaskIdAndUserId(taskId, userId)) {
            taskWatcherRepository.save(new TaskWatcher(task, member.getUser()));
        }
    }

    @Transactional
    public void unwatch(Long taskId, Long userId) {
        Task task = requireTask(taskId);
        projectPermissionService.requireMember(task.getProject().getId(), userId);
        taskWatcherRepository.deleteByTaskIdAndUserId(taskId, userId);
    }

    @Transactional
    public void delete(Long taskId, Long userId) {
        Task task = requireTask(taskId);
        requireWriteRole(task, userId);
        attachmentCleanup.deleteAllForTask(taskId);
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

    private TaskResponse toResponse(Task task, Long userId) {
        return taskResponseMapper.toResponse(
                task,
                taskWatcherRepository.countByTaskId(task.getId()),
                taskWatcherRepository.existsByTaskIdAndUserId(task.getId(), userId)
        );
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
