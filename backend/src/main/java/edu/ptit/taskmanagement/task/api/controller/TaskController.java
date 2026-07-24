package edu.ptit.taskmanagement.task.api.controller;

import edu.ptit.taskmanagement.common.security.AuthenticatedUser;
import edu.ptit.taskmanagement.task.api.dto.CreateTaskRequest;
import edu.ptit.taskmanagement.task.api.dto.TaskResponse;
import edu.ptit.taskmanagement.task.application.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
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
    public ResponseEntity<List<TaskResponse>> findAll(
            @PathVariable Long projectId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.ok(taskService.findAll(projectId, currentUser.id()));
    }

    @GetMapping("/tasks/{taskId}")
    public ResponseEntity<TaskResponse> findById(
            @PathVariable Long taskId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.ok(taskService.findById(taskId, currentUser.id()));
    }
}
