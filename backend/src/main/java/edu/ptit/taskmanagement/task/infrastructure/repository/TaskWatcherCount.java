package edu.ptit.taskmanagement.task.infrastructure.repository;

public interface TaskWatcherCount {
    Long getTaskId();

    long getWatcherCount();
}
