package edu.ptit.taskmanagement.notification.application.listener;

import edu.ptit.taskmanagement.comment.application.event.TaskCommentedEvent;
import edu.ptit.taskmanagement.notification.application.service.NotificationEmailService;
import edu.ptit.taskmanagement.task.application.event.TaskAssignedEvent;
import edu.ptit.taskmanagement.task.application.event.TaskStatusChangedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
public class NotificationEmailListener {
    private final NotificationEmailService emailService;

    public NotificationEmailListener(NotificationEmailService emailService) {
        this.emailService = emailService;
    }

    @Async("notificationExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTaskAssigned(TaskAssignedEvent event) {
        runSafely(event, () -> emailService.sendAssignment(event));
    }

    @Async("notificationExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTaskStatusChanged(TaskStatusChangedEvent event) {
        runSafely(event, () -> emailService.sendStatusChanged(event));
    }

    @Async("notificationExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTaskCommented(TaskCommentedEvent event) {
        runSafely(event, () -> emailService.sendCommentAdded(event));
    }

    private void runSafely(Object event, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException exception) {
            log.warn(
                    "Notification processing failed for event={}, error={}",
                    event,
                    exception.getClass().getSimpleName()
            );
        }
    }
}
