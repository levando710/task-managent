package edu.ptit.taskmanagement.member.api.dto;

import edu.ptit.taskmanagement.member.domain.enums.ProjectRole;
import jakarta.validation.constraints.NotNull;

public record UpdateProjectMemberRoleRequest(
        @NotNull(message = "Project role is required")
        ProjectRole role
) {
}
