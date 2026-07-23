package edu.ptit.taskmanagement.project.application.mapper;

import edu.ptit.taskmanagement.member.domain.entity.ProjectMember;
import edu.ptit.taskmanagement.project.api.dto.ProjectResponse;
import edu.ptit.taskmanagement.project.domain.entity.Project;
import org.springframework.stereotype.Component;

@Component
public class ProjectResponseMapper {
    public ProjectResponse toResponse(ProjectMember member) {
        Project project = member.getProject();
        return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                member.getRole(),
                project.getCreatedAt(),
                project.getUpdatedAt()
        );
    }
}
