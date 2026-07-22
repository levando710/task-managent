package edu.ptit.taskmanagement.project.api.dto;

import edu.ptit.taskmanagement.project.domain.rule.ProjectConstraints;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateProjectRequest(
        @NotBlank(message = "Project name is required")
        @Size(max = ProjectConstraints.NAME_MAX_LENGTH, message = "Project name must not exceed 255 characters")
        String name,

        @Size(max = ProjectConstraints.DESCRIPTION_MAX_LENGTH, message = "Project description must not exceed 5000 characters")
        String description
) {
}
