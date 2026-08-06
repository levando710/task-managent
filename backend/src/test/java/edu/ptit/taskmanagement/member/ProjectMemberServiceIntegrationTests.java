package edu.ptit.taskmanagement.member;

import edu.ptit.taskmanagement.common.exception.ConflictException;
import edu.ptit.taskmanagement.common.exception.ForbiddenException;
import edu.ptit.taskmanagement.common.exception.NotFoundException;
import edu.ptit.taskmanagement.common.exception.UnprocessableEntityException;
import edu.ptit.taskmanagement.member.api.dto.AddProjectMemberRequest;
import edu.ptit.taskmanagement.member.api.dto.ProjectMemberResponse;
import edu.ptit.taskmanagement.member.api.dto.UpdateProjectMemberRoleRequest;
import edu.ptit.taskmanagement.member.application.service.ProjectMemberService;
import edu.ptit.taskmanagement.member.domain.enums.ProjectRole;
import edu.ptit.taskmanagement.project.api.dto.CreateProjectRequest;
import edu.ptit.taskmanagement.project.api.dto.ProjectResponse;
import edu.ptit.taskmanagement.project.application.service.ProjectService;
import edu.ptit.taskmanagement.user.domain.entity.User;
import edu.ptit.taskmanagement.user.infrastructure.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class ProjectMemberServiceIntegrationTests {
    @Autowired
    private ProjectMemberService projectMemberService;

    @Autowired
    private ProjectService projectService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void ownerCanAddListChangeAndRemoveMember() {
        User owner = createUser("member-owner@example.com");
        User editor = createUser("member-editor@example.com");
        ProjectResponse project = createProject(owner);

        ProjectMemberResponse added = projectMemberService.add(
                project.id(),
                owner.getId(),
                new AddProjectMemberRequest("  MEMBER-EDITOR@EXAMPLE.COM ", ProjectRole.EDITOR)
        );
        List<ProjectMemberResponse> members = projectMemberService.findAll(project.id(), editor.getId());
        ProjectMemberResponse promoted = projectMemberService.changeRole(
                project.id(),
                editor.getId(),
                owner.getId(),
                new UpdateProjectMemberRoleRequest(ProjectRole.OWNER)
        );
        projectMemberService.remove(project.id(), editor.getId(), owner.getId());

        assertThat(added.email()).isEqualTo("member-editor@example.com");
        assertThat(members).extracting(ProjectMemberResponse::userId)
                .containsExactly(owner.getId(), editor.getId());
        assertThat(promoted.role()).isEqualTo(ProjectRole.OWNER);
        assertThat(projectMemberService.findAll(project.id(), owner.getId()))
                .extracting(ProjectMemberResponse::userId)
                .containsExactly(owner.getId());
    }

    @Test
    void editorCannotManageMembers() {
        User owner = createUser("member-permission-owner@example.com");
        User editor = createUser("member-permission-editor@example.com");
        User candidate = createUser("member-permission-candidate@example.com");
        ProjectResponse project = createProject(owner);
        projectMemberService.add(
                project.id(), owner.getId(),
                new AddProjectMemberRequest(editor.getEmail(), ProjectRole.EDITOR)
        );

        assertThatThrownBy(() -> projectMemberService.add(
                project.id(), editor.getId(),
                new AddProjectMemberRequest(candidate.getEmail(), ProjectRole.VIEWER)
        )).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void addRejectsUnknownAndDuplicateUsers() {
        User owner = createUser("member-duplicate-owner@example.com");
        User viewer = createUser("member-duplicate-viewer@example.com");
        ProjectResponse project = createProject(owner);
        projectMemberService.add(
                project.id(), owner.getId(),
                new AddProjectMemberRequest(viewer.getEmail(), ProjectRole.VIEWER)
        );

        assertThatThrownBy(() -> projectMemberService.add(
                project.id(), owner.getId(),
                new AddProjectMemberRequest(viewer.getEmail(), ProjectRole.EDITOR)
        )).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> projectMemberService.add(
                project.id(), owner.getId(),
                new AddProjectMemberRequest("missing@example.com", ProjectRole.VIEWER)
        )).isInstanceOf(NotFoundException.class);
    }

    @Test
    void lastOwnerCannotBeDemotedOrRemoved() {
        User owner = createUser("last-owner@example.com");
        ProjectResponse project = createProject(owner);

        assertThatThrownBy(() -> projectMemberService.changeRole(
                project.id(), owner.getId(), owner.getId(),
                new UpdateProjectMemberRoleRequest(ProjectRole.EDITOR)
        )).isInstanceOf(UnprocessableEntityException.class)
                .hasMessageContaining("at least one owner");
        assertThatThrownBy(() -> projectMemberService.remove(
                project.id(), owner.getId(), owner.getId()
        )).isInstanceOf(UnprocessableEntityException.class);
    }

    @Test
    void nonMemberCannotReadMemberRoster() {
        User owner = createUser("roster-owner@example.com");
        User outsider = createUser("roster-outsider@example.com");
        ProjectResponse project = createProject(owner);

        assertThatThrownBy(() -> projectMemberService.findAll(project.id(), outsider.getId()))
                .isInstanceOf(NotFoundException.class);
    }

    private ProjectResponse createProject(User owner) {
        return projectService.create(owner.getId(), new CreateProjectRequest("Member project", null));
    }

    private User createUser(String email) {
        return userRepository.save(new User(email, passwordEncoder.encode("password123")));
    }
}
