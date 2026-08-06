package edu.ptit.taskmanagement.member.application.service;

import edu.ptit.taskmanagement.common.exception.ConflictException;
import edu.ptit.taskmanagement.common.exception.NotFoundException;
import edu.ptit.taskmanagement.common.exception.UnprocessableEntityException;
import edu.ptit.taskmanagement.common.normalization.EmailNormalizer;
import edu.ptit.taskmanagement.member.api.dto.AddProjectMemberRequest;
import edu.ptit.taskmanagement.member.api.dto.ProjectMemberResponse;
import edu.ptit.taskmanagement.member.api.dto.UpdateProjectMemberRoleRequest;
import edu.ptit.taskmanagement.member.application.mapper.ProjectMemberResponseMapper;
import edu.ptit.taskmanagement.member.domain.entity.ProjectMember;
import edu.ptit.taskmanagement.member.domain.entity.ProjectMemberId;
import edu.ptit.taskmanagement.member.domain.enums.ProjectRole;
import edu.ptit.taskmanagement.member.infrastructure.repository.ProjectMemberRepository;
import edu.ptit.taskmanagement.project.domain.entity.Project;
import edu.ptit.taskmanagement.project.infrastructure.repository.ProjectRepository;
import edu.ptit.taskmanagement.task.infrastructure.repository.TaskRepository;
import edu.ptit.taskmanagement.user.domain.entity.User;
import edu.ptit.taskmanagement.user.infrastructure.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ProjectMemberService {
    private static final Set<ProjectRole> OWNER_ONLY = Set.of(ProjectRole.OWNER);

    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final ProjectPermissionService projectPermissionService;
    private final ProjectMemberResponseMapper responseMapper;

    public ProjectMemberService(
            ProjectMemberRepository projectMemberRepository,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            TaskRepository taskRepository,
            ProjectPermissionService projectPermissionService,
            ProjectMemberResponseMapper responseMapper
    ) {
        this.projectMemberRepository = projectMemberRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.taskRepository = taskRepository;
        this.projectPermissionService = projectPermissionService;
        this.responseMapper = responseMapper;
    }

    @Transactional(readOnly = true)
    public List<ProjectMemberResponse> findAll(Long projectId, Long currentUserId) {
        projectPermissionService.requireMember(projectId, currentUserId);
        return projectMemberRepository.findAllWithUserByProjectId(projectId).stream()
                .map(responseMapper::toResponse)
                .toList();
    }

    @Transactional
    public ProjectMemberResponse add(Long projectId, Long currentUserId, AddProjectMemberRequest request) {
        Project project = lockProjectAndRequireOwner(projectId, currentUserId);
        User user = userRepository.findByEmail(EmailNormalizer.normalize(request.email()))
                .orElseThrow(() -> new NotFoundException("MEMBER_USER_NOT_FOUND", "Registered user not found"));
        ProjectMemberId memberId = new ProjectMemberId(projectId, user.getId());
        if (projectMemberRepository.existsById(memberId)) {
            throw new ConflictException("PROJECT_MEMBER_EXISTS", "User is already a project member");
        }

        return responseMapper.toResponse(
                projectMemberRepository.save(new ProjectMember(project, user, request.role()))
        );
    }

    @Transactional
    public ProjectMemberResponse changeRole(
            Long projectId,
            Long userId,
            Long currentUserId,
            UpdateProjectMemberRoleRequest request
    ) {
        lockProjectAndRequireOwner(projectId, currentUserId);
        ProjectMember member = requireMember(projectId, userId);
        if (member.getRole() == request.role()) {
            return responseMapper.toResponse(member);
        }
        requireAnotherOwnerWhenRemovingOwnerRole(projectId, member, request.role());
        member.changeRole(request.role());
        return responseMapper.toResponse(member);
    }

    @Transactional
    public void remove(Long projectId, Long userId, Long currentUserId) {
        lockProjectAndRequireOwner(projectId, currentUserId);
        ProjectMember member = requireMember(projectId, userId);
        requireAnotherOwnerWhenRemovingOwnerRole(projectId, member, null);
        if (taskRepository.existsByProjectIdAndAssigneeId(projectId, userId)) {
            throw assignedTaskConflict();
        }
        try {
            projectMemberRepository.delete(member);
            projectMemberRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw assignedTaskConflict();
        }
    }

    private ConflictException assignedTaskConflict() {
        return new ConflictException(
                "PROJECT_MEMBER_HAS_ASSIGNED_TASKS",
                "Unassign this member's tasks before removing them"
        );
    }

    private Project lockProjectAndRequireOwner(Long projectId, Long currentUserId) {
        Project project = projectRepository.findByIdForUpdate(projectId)
                .orElseThrow(() -> new NotFoundException("PROJECT_NOT_FOUND", "Project not found"));
        projectPermissionService.requireRole(projectId, currentUserId, OWNER_ONLY);
        return project;
    }

    private ProjectMember requireMember(Long projectId, Long userId) {
        return projectMemberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new NotFoundException("PROJECT_MEMBER_NOT_FOUND", "Project member not found"));
    }

    private void requireAnotherOwnerWhenRemovingOwnerRole(
            Long projectId,
            ProjectMember member,
            ProjectRole nextRole
    ) {
        if (member.getRole() != ProjectRole.OWNER || nextRole == ProjectRole.OWNER) {
            return;
        }
        if (projectMemberRepository.countByProjectIdAndRole(projectId, ProjectRole.OWNER) <= 1) {
            throw new UnprocessableEntityException(
                    "LAST_PROJECT_OWNER",
                    "A project must always have at least one owner",
                    Map.of("userId", member.getUser().getId())
            );
        }
    }
}
