package edu.ptit.taskmanagement.notification.application.service;

import edu.ptit.taskmanagement.comment.application.event.TaskCommentedEvent;
import edu.ptit.taskmanagement.member.domain.entity.ProjectMemberId;
import edu.ptit.taskmanagement.member.infrastructure.repository.ProjectMemberRepository;
import edu.ptit.taskmanagement.notification.application.mail.EmailSender;
import edu.ptit.taskmanagement.notification.application.mail.OutboundEmail;
import edu.ptit.taskmanagement.task.application.event.TaskAssignedEvent;
import edu.ptit.taskmanagement.task.application.event.TaskStatusChangedEvent;
import edu.ptit.taskmanagement.task.domain.entity.Task;
import edu.ptit.taskmanagement.task.domain.enums.TaskStatus;
import edu.ptit.taskmanagement.task.infrastructure.repository.TaskRepository;
import edu.ptit.taskmanagement.task.infrastructure.repository.TaskWatcherRepository;
import edu.ptit.taskmanagement.user.domain.entity.User;
import edu.ptit.taskmanagement.user.infrastructure.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
public class NotificationEmailService {
    private final TaskRepository taskRepository;
    private final TaskWatcherRepository taskWatcherRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final EmailSender emailSender;
    private final String frontendUrl;

    public NotificationEmailService(
            TaskRepository taskRepository,
            TaskWatcherRepository taskWatcherRepository,
            ProjectMemberRepository projectMemberRepository,
            UserRepository userRepository,
            EmailSender emailSender,
            @Value("${app.frontend-url}") String frontendUrl
    ) {
        this.taskRepository = taskRepository;
        this.taskWatcherRepository = taskWatcherRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.userRepository = userRepository;
        this.emailSender = emailSender;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
    }

    @Transactional(readOnly = true)
    public void sendAssignment(TaskAssignedEvent event) {
        Task task = findTask(event.taskId());
        if (event.assigneeId().equals(event.actorId()) || !projectMemberRepository.existsById(
                new ProjectMemberId(task.getProject().getId(), event.assigneeId())
        )) {
            return;
        }
        userRepository.findById(event.assigneeId()).ifPresent(user -> send(
                user,
                "You were assigned: " + task.getTitle(),
                "You were assigned to task \"%s\".%n%nOpen task: %s"
                        .formatted(task.getTitle(), taskUrl(task.getId()))
        ));
    }

    @Transactional(readOnly = true)
    public void sendStatusChanged(TaskStatusChangedEvent event) {
        Task task = findTask(event.taskId());
        sendToCollaborators(
                task,
                event.actorId(),
                "Task moved to " + label(event.currentStatus()) + ": " + task.getTitle(),
                "Task \"%s\" moved from %s to %s.%n%nOpen task: %s".formatted(
                        task.getTitle(),
                        label(event.previousStatus()),
                        label(event.currentStatus()),
                        taskUrl(task.getId())
                )
        );
    }

    @Transactional(readOnly = true)
    public void sendCommentAdded(TaskCommentedEvent event) {
        Task task = findTask(event.taskId());
        sendToCollaborators(
                task,
                event.actorId(),
                "New comment: " + task.getTitle(),
                "A new comment was posted on task \"%s\".%n%nOpen task: %s"
                        .formatted(task.getTitle(), taskUrl(task.getId()))
        );
    }

    private void sendToCollaborators(Task task, Long actorId, String subject, String body) {
        Set<Long> recipientIds = new LinkedHashSet<>(
                taskWatcherRepository.findActiveWatcherUserIds(task.getId())
        );
        if (task.getAssigneeId() != null) {
            recipientIds.add(task.getAssigneeId());
        }
        recipientIds.remove(actorId);
        List<User> recipients = userRepository.findAllById(recipientIds);
        recipients.forEach(user -> send(user, subject, body));
    }

    private void send(User user, String subject, String body) {
        try {
            emailSender.send(new OutboundEmail(user.getEmail(), subject, body));
        } catch (RuntimeException exception) {
            log.warn(
                    "Email delivery failed for userId={}, error={}",
                    user.getId(),
                    exception.getClass().getSimpleName()
            );
        }
    }

    private Task findTask(Long taskId) {
        return taskRepository.findById(taskId).orElseThrow(
                () -> new IllegalStateException("Notification task no longer exists: " + taskId)
        );
    }

    private String taskUrl(Long taskId) {
        return frontendUrl + "/tasks/" + taskId;
    }

    private String label(TaskStatus status) {
        return switch (status) {
            case TODO -> "To do";
            case IN_PROGRESS -> "In progress";
            case DONE -> "Done";
        };
    }
}
