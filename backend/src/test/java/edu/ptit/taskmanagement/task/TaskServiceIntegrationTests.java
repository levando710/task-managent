package edu.ptit.taskmanagement.task;

import edu.ptit.taskmanagement.common.api.dto.PageResponse;
import edu.ptit.taskmanagement.common.exception.ConflictException;
import edu.ptit.taskmanagement.common.exception.ForbiddenException;
import edu.ptit.taskmanagement.common.exception.NotFoundException;
import edu.ptit.taskmanagement.common.exception.UnprocessableEntityException;
import edu.ptit.taskmanagement.member.domain.entity.ProjectMember;
import edu.ptit.taskmanagement.member.domain.enums.ProjectRole;
import edu.ptit.taskmanagement.member.infrastructure.repository.ProjectMemberRepository;
import edu.ptit.taskmanagement.member.application.service.ProjectMemberService;
import edu.ptit.taskmanagement.project.api.dto.CreateProjectRequest;
import edu.ptit.taskmanagement.project.api.dto.ProjectResponse;
import edu.ptit.taskmanagement.project.application.service.ProjectService;
import edu.ptit.taskmanagement.task.api.dto.CreateTaskRequest;
import edu.ptit.taskmanagement.task.api.dto.TaskResponse;
import edu.ptit.taskmanagement.task.api.dto.UpdateTaskAssigneeRequest;
import edu.ptit.taskmanagement.task.api.dto.UpdateTaskRequest;
import edu.ptit.taskmanagement.task.api.dto.UpdateTaskStatusRequest;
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
    private ProjectMemberService projectMemberService;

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
                new CreateTaskRequest(
                        "  Prepare release  ",
                        "  ## Checklist\n\n1. Run `mvn test`\n2. Verify **production**  ",
                        TaskPriority.HIGH
                )
        );

        assertThat(task.title()).isEqualTo("Prepare release");
        assertThat(task.description()).isEqualTo(
                "## Checklist\n\n1. Run `mvn test`\n2. Verify **production**"
        );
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

        PageResponse<TaskResponse> tasks = findTasks(project.id(), owner.getId());

        assertThat(tasks.content()).extracting(TaskResponse::id).containsExactly(created.id());
        assertThat(taskService.findById(created.id(), owner.getId()).projectId()).isEqualTo(project.id());
        assertThatThrownBy(() -> findTasks(project.id(), outsider.getId()))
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

    @Test
    void ownerCanUpdateAndDeleteTask() {
        User owner = createUser("task-update-owner@example.com");
        ProjectResponse project = createProject(owner, "Update project");
        TaskResponse created = taskService.create(
                project.id(),
                owner.getId(),
                new CreateTaskRequest("Draft title", null, TaskPriority.LOW)
        );

        TaskResponse updated = taskService.update(
                created.id(),
                owner.getId(),
                new UpdateTaskRequest("  Ready title  ", "  Ready description  ", TaskPriority.HIGH, created.version())
        );

        assertThat(updated.title()).isEqualTo("Ready title");
        assertThat(updated.description()).isEqualTo("Ready description");
        assertThat(updated.priority()).isEqualTo(TaskPriority.HIGH);
        assertThat(updated.version()).isGreaterThan(created.version());

        taskService.delete(updated.id(), owner.getId());

        assertThat(taskRepository.findById(updated.id())).isEmpty();
    }

    @Test
    void statusChangesFollowStateMachine() {
        User owner = createUser("task-state-owner@example.com");
        ProjectResponse project = createProject(owner, "State project");
        TaskResponse created = taskService.create(
                project.id(),
                owner.getId(),
                new CreateTaskRequest("Stateful task", null, TaskPriority.MEDIUM)
        );

        assertThatThrownBy(() -> taskService.updateStatus(
                created.id(),
                owner.getId(),
                new UpdateTaskStatusRequest(TaskStatus.DONE, created.version())
        )).isInstanceOf(UnprocessableEntityException.class)
                .hasMessageContaining("cannot transition");

        TaskResponse inProgress = taskService.updateStatus(
                created.id(),
                owner.getId(),
                new UpdateTaskStatusRequest(TaskStatus.IN_PROGRESS, created.version())
        );
        TaskResponse done = taskService.updateStatus(
                created.id(),
                owner.getId(),
                new UpdateTaskStatusRequest(TaskStatus.DONE, inProgress.version())
        );
        TaskResponse reopened = taskService.updateStatus(
                created.id(),
                owner.getId(),
                new UpdateTaskStatusRequest(TaskStatus.IN_PROGRESS, done.version())
        );

        assertThat(inProgress.status()).isEqualTo(TaskStatus.IN_PROGRESS);
        assertThat(done.status()).isEqualTo(TaskStatus.DONE);
        assertThat(reopened.status()).isEqualTo(TaskStatus.IN_PROGRESS);
    }

    @Test
    void staleTaskVersionIsRejected() {
        User owner = createUser("task-version-owner@example.com");
        ProjectResponse project = createProject(owner, "Version project");
        TaskResponse created = taskService.create(
                project.id(),
                owner.getId(),
                new CreateTaskRequest("Versioned task", null, TaskPriority.LOW)
        );
        taskService.update(
                created.id(),
                owner.getId(),
                new UpdateTaskRequest("First update", null, TaskPriority.MEDIUM, created.version())
        );

        assertThatThrownBy(() -> taskService.update(
                created.id(),
                owner.getId(),
                new UpdateTaskRequest("Stale update", null, TaskPriority.HIGH, created.version())
        )).isInstanceOf(ConflictException.class)
                .hasMessageContaining("reload");
    }

    @Test
    void viewerCannotUpdateStatusOrDeleteTask() {
        User owner = createUser("task-permission-owner@example.com");
        User viewer = createUser("task-permission-viewer@example.com");
        ProjectResponse project = createProject(owner, "Permission project");
        addMember(project.id(), owner.getId(), viewer, ProjectRole.VIEWER);
        TaskResponse task = taskService.create(
                project.id(),
                owner.getId(),
                new CreateTaskRequest("Protected task", null, TaskPriority.HIGH)
        );

        assertThatThrownBy(() -> taskService.updateStatus(
                task.id(),
                viewer.getId(),
                new UpdateTaskStatusRequest(TaskStatus.IN_PROGRESS, task.version())
        )).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> taskService.delete(task.id(), viewer.getId()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void taskListSupportsSearchFiltersAndStablePagination() {
        User owner = createUser("task-filter-owner@example.com");
        ProjectResponse project = createProject(owner, "Filtered project");
        TaskResponse release = taskService.create(
                project.id(),
                owner.getId(),
                new CreateTaskRequest("Prepare release", "Verify production", TaskPriority.HIGH)
        );
        TaskResponse documentation = taskService.create(
                project.id(),
                owner.getId(),
                new CreateTaskRequest("Write guide", "Release notes", TaskPriority.MEDIUM)
        );
        TaskResponse inProgress = taskService.updateStatus(
                release.id(),
                owner.getId(),
                new UpdateTaskStatusRequest(TaskStatus.IN_PROGRESS, release.version())
        );

        PageResponse<TaskResponse> keywordResult = taskService.findAll(
                project.id(), owner.getId(), "  RELEASE  ", null, null, 0, 10
        );
        PageResponse<TaskResponse> filteredResult = taskService.findAll(
                project.id(), owner.getId(), null, TaskStatus.IN_PROGRESS, TaskPriority.HIGH, 0, 10
        );
        PageResponse<TaskResponse> secondPage = taskService.findAll(
                project.id(), owner.getId(), null, null, null, 1, 1
        );

        assertThat(keywordResult.content()).extracting(TaskResponse::id)
                .containsExactlyInAnyOrder(inProgress.id(), documentation.id());
        assertThat(filteredResult.content()).extracting(TaskResponse::id).containsExactly(inProgress.id());
        assertThat(secondPage.totalElements()).isEqualTo(2);
        assertThat(secondPage.totalPages()).isEqualTo(2);
        assertThat(secondPage.content()).extracting(TaskResponse::id).containsExactly(inProgress.id());
    }

    @Test
    void ownerCanAssignProjectMemberButNotOutsider() {
        User owner = createUser("assignee-owner@example.com");
        User editor = createUser("assignee-editor@example.com");
        User outsider = createUser("assignee-outsider@example.com");
        ProjectResponse project = createProject(owner, "Assignment project");
        addMember(project.id(), owner.getId(), editor, ProjectRole.EDITOR);
        TaskResponse task = taskService.create(
                project.id(), owner.getId(),
                new CreateTaskRequest("Assigned task", null, TaskPriority.HIGH)
        );

        TaskResponse assigned = taskService.updateAssignee(
                task.id(), owner.getId(),
                new UpdateTaskAssigneeRequest(editor.getId(), task.version())
        );

        assertThat(assigned.assigneeId()).isEqualTo(editor.getId());
        assertThat(assigned.assigneeEmail()).isEqualTo(editor.getEmail());
        assertThatThrownBy(() -> taskService.updateAssignee(
                task.id(), owner.getId(),
                new UpdateTaskAssigneeRequest(outsider.getId(), assigned.version())
        )).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> projectMemberService.remove(project.id(), editor.getId(), owner.getId()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Unassign");
    }

    @Test
    void everyMemberCanWatchAndUnwatchTaskIdempotently() {
        User owner = createUser("watch-owner@example.com");
        User viewer = createUser("watch-viewer@example.com");
        ProjectResponse project = createProject(owner, "Watch project");
        addMember(project.id(), owner.getId(), viewer, ProjectRole.VIEWER);
        TaskResponse task = taskService.create(
                project.id(), owner.getId(),
                new CreateTaskRequest("Watched task", null, TaskPriority.MEDIUM)
        );

        taskService.watch(task.id(), viewer.getId());
        taskService.watch(task.id(), viewer.getId());
        TaskResponse watched = taskService.findById(task.id(), viewer.getId());
        taskService.unwatch(task.id(), viewer.getId());
        taskService.unwatch(task.id(), viewer.getId());
        TaskResponse unwatched = taskService.findById(task.id(), viewer.getId());

        assertThat(watched.watchedByCurrentUser()).isTrue();
        assertThat(watched.watcherCount()).isEqualTo(1);
        assertThat(unwatched.watchedByCurrentUser()).isFalse();
        assertThat(unwatched.watcherCount()).isZero();
    }

    private ProjectResponse createProject(User owner, String name) {
        return projectService.create(owner.getId(), new CreateProjectRequest(name, null));
    }

    private PageResponse<TaskResponse> findTasks(Long projectId, Long userId) {
        return taskService.findAll(projectId, userId, null, null, null, 0, 10);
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
