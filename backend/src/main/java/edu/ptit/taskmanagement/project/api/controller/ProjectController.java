package edu.ptit.taskmanagement.project.api.controller;

import edu.ptit.taskmanagement.common.config.OpenApiConfig;
import edu.ptit.taskmanagement.common.security.AuthenticatedUser;
import edu.ptit.taskmanagement.project.api.dto.CreateProjectRequest;
import edu.ptit.taskmanagement.project.api.dto.ProjectResponse;
import edu.ptit.taskmanagement.project.api.dto.UpdateProjectRequest;
import edu.ptit.taskmanagement.project.application.service.ProjectService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/projects")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class ProjectController {
    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @PostMapping
    public ResponseEntity<ProjectResponse> create(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody CreateProjectRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(projectService.create(currentUser.id(), request));
    }

    @GetMapping
    public ResponseEntity<List<ProjectResponse>> findMine(
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.ok(projectService.findMine(currentUser.id()));
    }

    @GetMapping("/{projectId}")
    public ResponseEntity<ProjectResponse> findById(
            @PathVariable Long projectId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.ok(projectService.findById(projectId, currentUser.id()));
    }

    @PatchMapping("/{projectId}")
    public ResponseEntity<ProjectResponse> update(
            @PathVariable Long projectId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody UpdateProjectRequest request
    ) {
        return ResponseEntity.ok(projectService.update(projectId, currentUser.id(), request));
    }

    @DeleteMapping("/{projectId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long projectId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        projectService.delete(projectId, currentUser.id());
        return ResponseEntity.noContent().build();
    }
}
