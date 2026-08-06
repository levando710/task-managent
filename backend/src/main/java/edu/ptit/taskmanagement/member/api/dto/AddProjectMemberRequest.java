package edu.ptit.taskmanagement.member.api.dto;

import edu.ptit.taskmanagement.member.domain.enums.ProjectRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AddProjectMemberRequest(
        @Email(message = "Email is invalid")
        @NotBlank(message = "Email is required")
        String email,

        @NotNull(message = "Project role is required")
        ProjectRole role
) {
}
