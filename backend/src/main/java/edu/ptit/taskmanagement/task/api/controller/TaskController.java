package edu.ptit.taskmanagement.task.api.controller;

import edu.ptit.taskmanagement.common.api.dto.PageResponse;
import edu.ptit.taskmanagement.common.config.OpenApiConfig;
import edu.ptit.taskmanagement.common.security.AuthenticatedUser;
import edu.ptit.taskmanagement.task.api.dto.CreateTaskRequest;
import edu.ptit.taskmanagement.task.api.dto.TaskResponse;
import edu.ptit.taskmanagement.task.api.dto.UpdateTaskAssigneeRequest;
import edu.ptit.taskmanagement.task.api.dto.UpdateTaskRequest;
import edu.ptit.taskmanagement.task.api.dto.UpdateTaskStatusRequest;
import edu.ptit.taskmanagement.task.application.service.TaskService;
import edu.ptit.taskmanagement.task.domain.enums.TaskPriority;
import edu.ptit.taskmanagement.task.domain.enums.TaskStatus;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class TaskController {
    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @PostMapping("/projects/{projectId}/tasks")
    public ResponseEntity<TaskResponse> create(
            @PathVariable Long projectId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody CreateTaskRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(taskService.create(projectId, currentUser.id(), request));
    }

    @GetMapping("/projects/{projectId}/tasks")
    public ResponseEntity<PageResponse<TaskResponse>> findAll(
            @PathVariable Long projectId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(required = false) @Size(max = 200) String keyword,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) TaskPriority priority,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size
    ) {
        return ResponseEntity.ok(taskService.findAll(
                projectId,
                currentUser.id(),
                keyword,
                status,
                priority,
                page,
                size
        ));
    }

    @GetMapping("/tasks/{taskId}")
    public ResponseEntity<TaskResponse> findById(
            @PathVariable Long taskId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.ok(taskService.findById(taskId, currentUser.id()));
    }

    @PatchMapping("/tasks/{taskId}")
    public ResponseEntity<TaskResponse> update(
            @PathVariable Long taskId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody UpdateTaskRequest request
    ) {
        return ResponseEntity.ok(taskService.update(taskId, currentUser.id(), request));
    }

    @PatchMapping("/tasks/{taskId}/status")
    public ResponseEntity<TaskResponse> updateStatus(
            @PathVariable Long taskId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody UpdateTaskStatusRequest request
    ) {
        return ResponseEntity.ok(taskService.updateStatus(taskId, currentUser.id(), request));
    }

    @PatchMapping("/tasks/{taskId}/assignee")
    public ResponseEntity<TaskResponse> updateAssignee(
            @PathVariable Long taskId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody UpdateTaskAssigneeRequest request
    ) {
        return ResponseEntity.ok(taskService.updateAssignee(taskId, currentUser.id(), request));
    }

    @PostMapping("/tasks/{taskId}/watch")
    public ResponseEntity<Void> watch(
            @PathVariable Long taskId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        taskService.watch(taskId, currentUser.id());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/tasks/{taskId}/watch")
    public ResponseEntity<Void> unwatch(
            @PathVariable Long taskId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        taskService.unwatch(taskId, currentUser.id());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/tasks/{taskId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long taskId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        taskService.delete(taskId, currentUser.id());
        return ResponseEntity.noContent().build();
    }
}
