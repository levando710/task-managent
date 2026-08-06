package edu.ptit.taskmanagement.project.application.service;


import edu.ptit.taskmanagement.common.exception.UnauthorizedException;
import edu.ptit.taskmanagement.member.application.service.ProjectPermissionService;
import edu.ptit.taskmanagement.member.domain.entity.ProjectMember;
import edu.ptit.taskmanagement.member.domain.enums.ProjectRole;
import edu.ptit.taskmanagement.member.infrastructure.repository.ProjectMemberRepository;
import edu.ptit.taskmanagement.project.api.dto.CreateProjectRequest;
import edu.ptit.taskmanagement.project.api.dto.ProjectResponse;
import edu.ptit.taskmanagement.project.api.dto.UpdateProjectRequest;
import edu.ptit.taskmanagement.project.application.mapper.ProjectResponseMapper;
import edu.ptit.taskmanagement.project.application.port.ProjectAttachmentCleanup;
import edu.ptit.taskmanagement.project.domain.entity.Project;
import edu.ptit.taskmanagement.project.infrastructure.repository.ProjectRepository;
import edu.ptit.taskmanagement.task.infrastructure.repository.TaskRepository;
import edu.ptit.taskmanagement.user.domain.entity.User;
import edu.ptit.taskmanagement.user.infrastructure.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class ProjectService {
    private static final Set<ProjectRole> OWNER_ONLY = Set.of(ProjectRole.OWNER);

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final ProjectResponseMapper projectResponseMapper;
    private final ProjectPermissionService projectPermissionService;
    private final TaskRepository taskRepository;
    private final ProjectAttachmentCleanup attachmentCleanup;

    public ProjectService(
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            UserRepository userRepository,
            ProjectResponseMapper projectResponseMapper,
            ProjectPermissionService projectPermissionService,
            TaskRepository taskRepository,
            ProjectAttachmentCleanup attachmentCleanup
    ) {
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.userRepository = userRepository;
        this.projectResponseMapper = projectResponseMapper;
        this.projectPermissionService = projectPermissionService;
        this.taskRepository = taskRepository;
        this.attachmentCleanup = attachmentCleanup;
    }

    @Transactional
    public ProjectResponse create(Long userId, CreateProjectRequest request) {
        User creator = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("USER_NOT_FOUND", "Authenticated user not found"));

        Project project = new Project(creator, request.name().trim(), normalizeDescription(request.description()));
        projectRepository.save(project);

        // Project và membership OWNER được ghi trong cùng transaction để Project không tồn tại thiếu Owner.
        ProjectMember owner = new ProjectMember(project, creator, ProjectRole.OWNER);
        projectMemberRepository.save(owner);

        return projectResponseMapper.toResponse(owner);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> findMine(Long userId) {
        // Truy vấn qua membership để cùng một luồng hỗ trợ cả Project sở hữu và Project được chia sẻ.
        return projectMemberRepository.findAllWithProjectByUserId(userId).stream()
                .map(projectResponseMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProjectResponse findById(Long projectId, Long userId) {
        ProjectMember member = projectPermissionService.requireMember(projectId, userId);
        return projectResponseMapper.toResponse(member);
    }

    @Transactional
    public ProjectResponse update(Long projectId, Long userId, UpdateProjectRequest request) {
        ProjectMember owner = projectPermissionService.requireRole(projectId, userId, OWNER_ONLY);
        owner.getProject().update(request.name().trim(), normalizeDescription(request.description()));
        return projectResponseMapper.toResponse(owner);
    }

    @Transactional
    public void delete(Long projectId, Long userId) {
        ProjectMember owner = projectPermissionService.requireRole(projectId, userId, OWNER_ONLY);
        Project project = owner.getProject();

        // Xóa theo thứ tự phụ thuộc để không vi phạm khóa ngoại của Project.
        attachmentCleanup.deleteAllForProject(projectId);
        taskRepository.deleteAllByProjectId(projectId);
        projectMemberRepository.deleteAllByProjectId(projectId);
        projectRepository.delete(project);
    }

    private String normalizeDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        return description.trim();
    }
}
