package edu.ptit.taskmanagement.notification;

import edu.ptit.taskmanagement.comment.api.dto.CreateCommentRequest;
import edu.ptit.taskmanagement.comment.application.service.CommentService;
import edu.ptit.taskmanagement.member.api.dto.AddProjectMemberRequest;
import edu.ptit.taskmanagement.member.application.service.ProjectMemberService;
import edu.ptit.taskmanagement.member.domain.enums.ProjectRole;
import edu.ptit.taskmanagement.notification.application.mail.EmailSender;
import edu.ptit.taskmanagement.notification.application.mail.OutboundEmail;
import edu.ptit.taskmanagement.project.api.dto.CreateProjectRequest;
import edu.ptit.taskmanagement.project.api.dto.ProjectResponse;
import edu.ptit.taskmanagement.project.application.service.ProjectService;
import edu.ptit.taskmanagement.task.api.dto.CreateTaskRequest;
import edu.ptit.taskmanagement.task.api.dto.TaskResponse;
import edu.ptit.taskmanagement.task.api.dto.UpdateTaskAssigneeRequest;
import edu.ptit.taskmanagement.task.api.dto.UpdateTaskStatusRequest;
import edu.ptit.taskmanagement.task.application.service.TaskService;
import edu.ptit.taskmanagement.task.domain.enums.TaskPriority;
import edu.ptit.taskmanagement.task.domain.enums.TaskStatus;
import edu.ptit.taskmanagement.user.domain.entity.User;
import edu.ptit.taskmanagement.user.infrastructure.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

@SpringBootTest
class NotificationEmailIntegrationTests {
    @Autowired
    private TaskService taskService;

    @Autowired
    private CommentService commentService;

    @Autowired
    private ProjectService projectService;

    @Autowired
    private ProjectMemberService projectMemberService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private EmailSender emailSender;

    @Test
    void committedCollaborationEventsSendDeduplicatedEmailsAndExcludeActor() {
        User owner = createUser("mail-owner@example.com");
        User editor = createUser("mail-editor@example.com");
        User viewer = createUser("mail-viewer@example.com");
        ProjectResponse project = projectService.create(
                owner.getId(), new CreateProjectRequest("Mail project", null)
        );
        addMember(project.id(), owner.getId(), editor, ProjectRole.EDITOR);
        addMember(project.id(), owner.getId(), viewer, ProjectRole.VIEWER);
        TaskResponse task = taskService.create(
                project.id(), owner.getId(),
                new CreateTaskRequest("Release notes", null, TaskPriority.HIGH)
        );
        taskService.watch(task.id(), viewer.getId());

        TaskResponse assigned = taskService.updateAssignee(
                task.id(), owner.getId(), new UpdateTaskAssigneeRequest(editor.getId(), task.version())
        );
        ArgumentCaptor<OutboundEmail> assignment = ArgumentCaptor.forClass(OutboundEmail.class);
        verify(emailSender, timeout(3000)).send(assignment.capture());
        assertThat(assignment.getValue().recipient()).isEqualTo(editor.getEmail());
        assertThat(assignment.getValue().subject()).contains("assigned", task.title());

        clearInvocations(emailSender);
        TaskResponse inProgress = taskService.updateStatus(
                task.id(), owner.getId(),
                new UpdateTaskStatusRequest(TaskStatus.IN_PROGRESS, assigned.version())
        );
        ArgumentCaptor<OutboundEmail> status = ArgumentCaptor.forClass(OutboundEmail.class);
        verify(emailSender, timeout(3000).times(2)).send(status.capture());
        assertThat(recipients(status.getAllValues())).containsExactlyInAnyOrder(editor.getEmail(), viewer.getEmail());
        assertThat(status.getAllValues()).allSatisfy(email -> assertThat(email.subject()).contains("In progress"));

        clearInvocations(emailSender);
        commentService.create(task.id(), editor.getId(), new CreateCommentRequest("Ready for review"));
        ArgumentCaptor<OutboundEmail> comment = ArgumentCaptor.forClass(OutboundEmail.class);
        verify(emailSender, timeout(3000)).send(comment.capture());
        assertThat(comment.getValue().recipient()).isEqualTo(viewer.getEmail());
        assertThat(comment.getValue().subject()).contains("New comment");
        assertThat(inProgress.status()).isEqualTo(TaskStatus.IN_PROGRESS);
    }

    @Test
    void emailFailureDoesNotRollbackAssignment() {
        User owner = createUser("mail-failure-owner@example.com");
        User editor = createUser("mail-failure-editor@example.com");
        ProjectResponse project = projectService.create(
                owner.getId(), new CreateProjectRequest("Failure-safe mail", null)
        );
        addMember(project.id(), owner.getId(), editor, ProjectRole.EDITOR);
        TaskResponse task = taskService.create(
                project.id(), owner.getId(),
                new CreateTaskRequest("Committed assignment", null, TaskPriority.MEDIUM)
        );
        doThrow(new IllegalStateException("SMTP unavailable")).when(emailSender).send(any());

        TaskResponse assigned = taskService.updateAssignee(
                task.id(), owner.getId(), new UpdateTaskAssigneeRequest(editor.getId(), task.version())
        );
        verify(emailSender, timeout(3000)).send(any());

        assertThat(assigned.assigneeId()).isEqualTo(editor.getId());
        assertThat(taskService.findById(task.id(), owner.getId()).assigneeId()).isEqualTo(editor.getId());
    }

    private List<String> recipients(List<OutboundEmail> emails) {
        return emails.stream().map(OutboundEmail::recipient).toList();
    }

    private void addMember(Long projectId, Long ownerId, User user, ProjectRole role) {
        projectMemberService.add(projectId, ownerId, new AddProjectMemberRequest(user.getEmail(), role));
    }

    private User createUser(String email) {
        return userRepository.save(new User(email, passwordEncoder.encode("password123")));
    }
}
