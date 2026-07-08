package edu.ptit.taskmanagement.entity;

import java.util.List;

public enum TaskStatus {
    TODO,
    IN_PROGRESS,
    DONE;

    public List<TaskStatus> allowedTransitions() {
        return switch (this) {
            case TODO -> List.of(IN_PROGRESS);
            case IN_PROGRESS -> List.of(TODO, DONE);
            case DONE -> List.of(IN_PROGRESS);
        };
    }

    public boolean canTransitionTo(TaskStatus nextStatus) {
        return allowedTransitions().contains(nextStatus);
    }
}
