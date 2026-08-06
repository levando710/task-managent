package edu.ptit.taskmanagement.task.application.port;

public interface TaskAttachmentCleanup {
    void deleteAllForTask(Long taskId);
}
