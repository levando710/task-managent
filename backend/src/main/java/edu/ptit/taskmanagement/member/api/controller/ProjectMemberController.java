package edu.ptit.taskmanagement.member.api.controller;

import edu.ptit.taskmanagement.common.config.OpenApiConfig;
import edu.ptit.taskmanagement.common.security.AuthenticatedUser;
import edu.ptit.taskmanagement.member.api.dto.AddProjectMemberRequest;
import edu.ptit.taskmanagement.member.api.dto.ProjectMemberResponse;
import edu.ptit.taskmanagement.member.api.dto.UpdateProjectMemberRoleRequest;
import edu.ptit.taskmanagement.member.application.service.ProjectMemberService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/members")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class ProjectMemberController {
    private final ProjectMemberService projectMemberService;

    public ProjectMemberController(ProjectMemberService projectMemberService) {
        this.projectMemberService = projectMemberService;
    }

    @GetMapping
    public ResponseEntity<List<ProjectMemberResponse>> findAll(
            @PathVariable Long projectId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.ok(projectMemberService.findAll(projectId, currentUser.id()));
    }

    @PostMapping
    public ResponseEntity<ProjectMemberResponse> add(
            @PathVariable Long projectId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody AddProjectMemberRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(projectMemberService.add(projectId, currentUser.id(), request));
    }

    @PatchMapping("/{userId}/role")
    public ResponseEntity<ProjectMemberResponse> changeRole(
            @PathVariable Long projectId,
            @PathVariable Long userId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody UpdateProjectMemberRoleRequest request
    ) {
        return ResponseEntity.ok(
                projectMemberService.changeRole(projectId, userId, currentUser.id(), request)
        );
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> remove(
            @PathVariable Long projectId,
            @PathVariable Long userId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        projectMemberService.remove(projectId, userId, currentUser.id());
        return ResponseEntity.noContent().build();
    }
}
