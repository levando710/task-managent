package edu.ptit.taskmanagement.project;

import edu.ptit.taskmanagement.common.exception.ForbiddenException;
import edu.ptit.taskmanagement.common.exception.NotFoundException;
import edu.ptit.taskmanagement.member.application.service.ProjectPermissionService;
import edu.ptit.taskmanagement.member.domain.entity.ProjectMember;
import edu.ptit.taskmanagement.member.domain.enums.ProjectRole;
import edu.ptit.taskmanagement.member.infrastructure.repository.ProjectMemberRepository;
import edu.ptit.taskmanagement.project.api.dto.CreateProjectRequest;
import edu.ptit.taskmanagement.project.api.dto.ProjectResponse;
import edu.ptit.taskmanagement.project.api.dto.UpdateProjectRequest;
import edu.ptit.taskmanagement.project.application.service.ProjectService;
import edu.ptit.taskmanagement.user.domain.entity.User;
import edu.ptit.taskmanagement.user.infrastructure.repository.UserRepository;
import jakarta.transaction.Transactional;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class ProjectServiceIntegrationTests {
    @Autowired
    private ProjectService projectService;

    @Autowired
    private ProjectPermissionService projectPermissionService;

    @Autowired
    private ProjectMemberRepository projectMemberRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private Validator validator;

    @Test
    void createProjectAlsoCreatesOwnerMembership() {
        User user = createUser("owner@example.com");

        ProjectResponse response = projectService.create(
                user.getId(),
                new CreateProjectRequest(
                        "  Delivery workspace  ",
                        "  ## Release plan\n\n- [ ] Review **scope**\n- [ ] Ship  "
                )
        );

        ProjectMember membership = projectMemberRepository
                .findByProjectIdAndUserId(response.id(), user.getId())
                .orElseThrow();

        assertThat(response.name()).isEqualTo("Delivery workspace");
        assertThat(response.description()).isEqualTo(
                "## Release plan\n\n- [ ] Review **scope**\n- [ ] Ship"
        );
        assertThat(response.role()).isEqualTo(ProjectRole.OWNER);
        assertThat(membership.getRole()).isEqualTo(ProjectRole.OWNER);
    }

    @Test
    void findMineOnlyReturnsProjectsForCurrentMember() {
        User firstUser = createUser("first@example.com");
        User secondUser = createUser("second@example.com");
        projectService.create(firstUser.getId(), new CreateProjectRequest("First project", null));
        projectService.create(secondUser.getId(), new CreateProjectRequest("Second project", null));

        List<ProjectResponse> firstUserProjects = projectService.findMine(firstUser.getId());
        List<ProjectResponse> secondUserProjects = projectService.findMine(secondUser.getId());

        assertThat(firstUserProjects).extracting(ProjectResponse::name).containsExactly("First project");
        assertThat(secondUserProjects).extracting(ProjectResponse::name).containsExactly("Second project");
    }

    @Test
    void projectRequestRejectsBlankName() {
        Set<ConstraintViolation<CreateProjectRequest>> violations = validator.validate(
                new CreateProjectRequest("   ", "Description")
        );

        assertThat(violations).extracting(ConstraintViolation::getMessage)
                .contains("Project name is required");
    }

    @Test
    void permissionServiceHidesProjectFromNonMember() {
        User owner = createUser("permission-owner@example.com");
        User outsider = createUser("outsider@example.com");
        ProjectResponse project = projectService.create(
                owner.getId(),
                new CreateProjectRequest("Private project", null)
        );

        assertThatThrownBy(() -> projectPermissionService.requireMember(project.id(), outsider.getId()))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Project not found");
    }

    @Test
    void projectDetailIsAvailableToMemberButHiddenFromNonMember() {
        User owner = createUser("detail-owner@example.com");
        User editor = createUser("detail-editor@example.com");
        User outsider = createUser("detail-outsider@example.com");
        ProjectResponse project = projectService.create(
                owner.getId(),
                new CreateProjectRequest("Member project", null)
        );
        ProjectMember ownerMembership = projectMemberRepository
                .findByProjectIdAndUserId(project.id(), owner.getId())
                .orElseThrow();
        projectMemberRepository.save(
                new ProjectMember(ownerMembership.getProject(), editor, ProjectRole.EDITOR)
        );

        ProjectResponse memberView = projectService.findById(project.id(), editor.getId());

        assertThat(memberView.role()).isEqualTo(ProjectRole.EDITOR);
        assertThatThrownBy(() -> projectService.findById(project.id(), outsider.getId()))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Project not found");
    }

    @Test
    void onlyOwnerCanUpdateProject() {
        User owner = createUser("update-owner@example.com");
        User editor = createUser("update-editor@example.com");
        ProjectResponse project = projectService.create(
                owner.getId(),
                new CreateProjectRequest("Before update", "Old description")
        );
        ProjectMember ownerMembership = projectMemberRepository
                .findByProjectIdAndUserId(project.id(), owner.getId())
                .orElseThrow();
        projectMemberRepository.save(
                new ProjectMember(ownerMembership.getProject(), editor, ProjectRole.EDITOR)
        );

        assertThatThrownBy(() -> projectService.update(
                project.id(),
                editor.getId(),
                new UpdateProjectRequest("Forbidden update", null)
        )).isInstanceOf(ForbiddenException.class);

        ProjectResponse updated = projectService.update(
                project.id(),
                owner.getId(),
                new UpdateProjectRequest("  Updated project  ", "  Updated description  ")
        );

        assertThat(updated.name()).isEqualTo("Updated project");
        assertThat(updated.description()).isEqualTo("Updated description");
    }

    @Test
    void onlyOwnerCanDeleteProject() {
        User owner = createUser("delete-owner@example.com");
        User editor = createUser("delete-editor@example.com");
        ProjectResponse project = projectService.create(
                owner.getId(),
                new CreateProjectRequest("Project to delete", null)
        );
        ProjectMember ownerMembership = projectMemberRepository
                .findByProjectIdAndUserId(project.id(), owner.getId())
                .orElseThrow();
        projectMemberRepository.save(
                new ProjectMember(ownerMembership.getProject(), editor, ProjectRole.EDITOR)
        );

        assertThatThrownBy(() -> projectService.delete(project.id(), editor.getId()))
                .isInstanceOf(ForbiddenException.class);

        projectService.delete(project.id(), owner.getId());

        assertThatThrownBy(() -> projectService.findById(project.id(), owner.getId()))
                .isInstanceOf(NotFoundException.class);
    }

    private User createUser(String email) {
        return userRepository.save(new User(email, passwordEncoder.encode("password123")));
    }
}
