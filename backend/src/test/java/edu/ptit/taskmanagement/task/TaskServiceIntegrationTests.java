package edu.ptit.taskmanagement.task;

import edu.ptit.taskmanagement.common.exception.ForbiddenException;
import edu.ptit.taskmanagement.common.exception.NotFoundException;
import edu.ptit.taskmanagement.member.domain.entity.ProjectMember;
import edu.ptit.taskmanagement.member.domain.enums.ProjectRole;
import edu.ptit.taskmanagement.member.infrastructure.repository.ProjectMemberRepository;
import edu.ptit.taskmanagement.project.api.dto.CreateProjectRequest;
import edu.ptit.taskmanagement.project.api.dto.ProjectResponse;
import edu.ptit.taskmanagement.project.application.service.ProjectService;
import edu.ptit.taskmanagement.task.api.dto.CreateTaskRequest;
import edu.ptit.taskmanagement.task.api.dto.TaskResponse;
import edu.ptit.taskmanagement.task.application.service.TaskService;
import edu.ptit.taskmanagement.task.domain.enums.TaskPriority;
import edu.ptit.taskmanagement.task.domain.enums.TaskStatus;
import edu.ptit.taskmanagement.task.infrastructure.repository.TaskRepository;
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
class TaskServiceIntegrationTests {
    @Autowired
    private TaskService taskService;

    @Autowired
    private ProjectService projectService;

    @Autowired
    private ProjectMemberRepository projectMemberRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private Validator validator;

    @Test
    void ownerCanCreateTaskWithNormalizedContent() {
        User owner = createUser("task-owner@example.com");
        ProjectResponse project = createProject(owner, "Delivery");

        TaskResponse task = taskService.create(
                project.id(),
                owner.getId(),
                new CreateTaskRequest("  Prepare release  ", "  Verify the checklist  ", TaskPriority.HIGH)
        );

        assertThat(task.title()).isEqualTo("Prepare release");
        assertThat(task.description()).isEqualTo("Verify the checklist");
        assertThat(task.status()).isEqualTo(TaskStatus.TODO);
        assertThat(task.priority()).isEqualTo(TaskPriority.HIGH);
    }

    @Test
    void editorCanCreateTaskButViewerCannot() {
        User owner = createUser("role-owner@example.com");
        User editor = createUser("role-editor@example.com");
        User viewer = createUser("role-viewer@example.com");
        ProjectResponse project = createProject(owner, "Shared project");
        addMember(project.id(), owner.getId(), editor, ProjectRole.EDITOR);
        addMember(project.id(), owner.getId(), viewer, ProjectRole.VIEWER);

        TaskResponse created = taskService.create(
                project.id(),
                editor.getId(),
                new CreateTaskRequest("Editor task", null, TaskPriority.MEDIUM)
        );

        assertThat(created.title()).isEqualTo("Editor task");
        assertThatThrownBy(() -> taskService.create(
                project.id(),
                viewer.getId(),
                new CreateTaskRequest("Viewer task", null, TaskPriority.LOW)
        )).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void listAndDetailAreIsolatedByProjectMembership() {
        User owner = createUser("isolation-owner@example.com");
        User outsider = createUser("isolation-outsider@example.com");
        ProjectResponse project = createProject(owner, "Private tasks");
        TaskResponse created = taskService.create(
                project.id(),
                owner.getId(),
                new CreateTaskRequest("Private task", null, TaskPriority.LOW)
        );

        List<TaskResponse> tasks = taskService.findAll(project.id(), owner.getId());

        assertThat(tasks).extracting(TaskResponse::id).containsExactly(created.id());
        assertThat(taskService.findById(created.id(), owner.getId()).projectId()).isEqualTo(project.id());
        assertThatThrownBy(() -> taskService.findAll(project.id(), outsider.getId()))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> taskService.findById(created.id(), outsider.getId()))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void deletingProjectCascadesTasks() {
        User owner = createUser("cascade-owner@example.com");
        ProjectResponse project = createProject(owner, "Cascade project");
        TaskResponse task = taskService.create(
                project.id(),
                owner.getId(),
                new CreateTaskRequest("Cascade task", null, TaskPriority.HIGH)
        );

        projectService.delete(project.id(), owner.getId());

        assertThat(taskRepository.findById(task.id())).isEmpty();
    }

    @Test
    void createTaskRejectsBlankTitleAndMissingPriority() {
        Set<ConstraintViolation<CreateTaskRequest>> violations = validator.validate(
                new CreateTaskRequest("   ", null, null)
        );

        assertThat(violations).extracting(ConstraintViolation::getMessage)
                .contains("Task title is required", "Task priority is required");
    }

    private ProjectResponse createProject(User owner, String name) {
        return projectService.create(owner.getId(), new CreateProjectRequest(name, null));
    }

    private void addMember(Long projectId, Long ownerId, User user, ProjectRole role) {
        ProjectMember owner = projectMemberRepository
                .findByProjectIdAndUserId(projectId, ownerId)
                .orElseThrow();
        projectMemberRepository.save(new ProjectMember(owner.getProject(), user, role));
    }

    private User createUser(String email) {
        return userRepository.save(new User(email, passwordEncoder.encode("password123")));
    }
}
