package edu.ptit.taskmanagement.member.application.mapper;

import edu.ptit.taskmanagement.member.api.dto.ProjectMemberResponse;
import edu.ptit.taskmanagement.member.domain.entity.ProjectMember;
import org.springframework.stereotype.Component;

@Component
public class ProjectMemberResponseMapper {
    public ProjectMemberResponse toResponse(ProjectMember member) {
        return new ProjectMemberResponse(
                member.getUser().getId(),
                member.getUser().getEmail(),
                member.getRole(),
                member.getCreatedAt()
        );
    }
}
