package edu.ptit.taskmanagement.project.api.dto;

import edu.ptit.taskmanagement.member.domain.enums.ProjectRole;

import java.time.Instant;

public record ProjectResponse(
        Long id,
        String name,
        String description,
        ProjectRole role,
        Instant createdAt,
        Instant updatedAt
) {
}
