import { Link } from 'react-router-dom'
import { buildTaskDetailPath } from '../../routes/routePath'
import { MarkdownContent } from '../../shared/components/MarkdownContent'
import { TaskStatusLabel } from '../constants/taskStatus'

export function TaskCard({ task, index }) {
  return (
    <Link className="task-card" to={buildTaskDetailPath(task.id)}>
      <span className="task-card__index">{String(index + 1).padStart(2, '0')}</span>
      <div className="task-card__body">
        <div className="task-card__meta">
          <span className={`task-status task-status--${task.status.toLowerCase()}`}>
            {TaskStatusLabel[task.status]}
          </span>
          <span className={`task-priority task-priority--${task.priority.toLowerCase()}`}>
            {task.priority.toLowerCase()} priority
          </span>
        </div>
        <h3>{task.title}</h3>
        <MarkdownContent source={task.description || 'No description provided.'} compact />
      </div>
      <span className="task-card__arrow" aria-hidden="true">↗</span>
    </Link>
  )
}
