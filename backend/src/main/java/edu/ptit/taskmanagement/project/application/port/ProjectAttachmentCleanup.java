package edu.ptit.taskmanagement.project.application.port;

public interface ProjectAttachmentCleanup {
    void deleteAllForProject(Long projectId);
}
