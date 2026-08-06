package edu.ptit.taskmanagement.member.api.dto;

import edu.ptit.taskmanagement.member.domain.enums.ProjectRole;

import java.time.Instant;

public record ProjectMemberResponse(
        Long userId,
        String email,
        ProjectRole role,
        Instant joinedAt
) {
}
