ALTER TABLE tasks ADD COLUMN assignee_id BIGINT;

CREATE INDEX idx_tasks_project_assignee ON tasks (project_id, assignee_id);

ALTER TABLE tasks
    ADD CONSTRAINT fk_tasks_assignee_membership
    FOREIGN KEY (project_id, assignee_id)
    REFERENCES project_members (project_id, user_id)
    ON DELETE RESTRICT;

CREATE TABLE task_watchers (
    task_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (task_id, user_id),
    CONSTRAINT fk_task_watchers_task FOREIGN KEY (task_id) REFERENCES tasks (id) ON DELETE CASCADE,
    CONSTRAINT fk_task_watchers_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_task_watchers_user_task ON task_watchers (user_id, task_id);
