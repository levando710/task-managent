export function TaskCollaborationPanel({
  task,
  members,
  canAssign,
  pendingAction,
  onAssigneeChange,
  onToggleWatch,
}) {
  return (
    <section className="task-collaboration" aria-labelledby="task-collaboration-title">
      <div className="task-collaboration__heading">
        <p className="eyebrow">Ownership signal</p>
        <h2 id="task-collaboration-title">People around this task</h2>
      </div>

      <label className="task-collaboration__assignee">
        <span>Assignee</span>
        {canAssign ? (
          <select
            value={task.assigneeId ?? ''}
            disabled={Boolean(pendingAction)}
            onChange={(event) => onAssigneeChange(event.target.value || null)}
          >
            <option value="">Unassigned</option>
            {members.map((member) => (
              <option key={member.userId} value={member.userId}>{member.email}</option>
            ))}
          </select>
        ) : <strong>{task.assigneeEmail || 'Unassigned'}</strong>}
      </label>

      <div className="task-collaboration__watchers">
        <span>{task.watcherCount} {task.watcherCount === 1 ? 'watcher' : 'watchers'}</span>
        <button
          type="button"
          className={task.watchedByCurrentUser ? 'is-watching' : ''}
          disabled={Boolean(pendingAction)}
          onClick={onToggleWatch}
        >
          {pendingAction === 'watch' ? 'Saving...' : task.watchedByCurrentUser ? 'Watching' : 'Watch task'}
          <i aria-hidden="true" />
        </button>
      </div>
    </section>
  )
}
