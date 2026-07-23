package edu.ptit.taskmanagement.member.application.service;

import edu.ptit.taskmanagement.common.exception.ForbiddenException;
import edu.ptit.taskmanagement.common.exception.NotFoundException;
import edu.ptit.taskmanagement.member.domain.entity.ProjectMember;
import edu.ptit.taskmanagement.member.domain.enums.ProjectRole;
import edu.ptit.taskmanagement.member.infrastructure.repository.ProjectMemberRepository;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
public class ProjectPermissionService {
    private final ProjectMemberRepository projectMemberRepository;

    public ProjectPermissionService(ProjectMemberRepository projectMemberRepository) {
        this.projectMemberRepository = projectMemberRepository;
    }

    public ProjectMember requireMember(Long projectId, Long userId) {
        // Trả 404 cho non-member để không làm lộ sự tồn tại của Project.
        return projectMemberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new NotFoundException("PROJECT_NOT_FOUND", "Project not found"));
    }

    public ProjectMember requireRole(Long projectId, Long userId, Set<ProjectRole> allowedRoles) {
        ProjectMember member = requireMember(projectId, userId);
        if (!allowedRoles.contains(member.getRole())) {
            throw new ForbiddenException("PROJECT_PERMISSION_DENIED", "Project permission denied");
        }
        return member;
    }
}
