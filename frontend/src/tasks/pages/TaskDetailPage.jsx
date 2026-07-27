import { Link, useLoaderData } from 'react-router-dom'
import { buildProjectDetailPath, RoutePath } from '../../routes/routePath'
import { TaskStatusLabel } from '../constants/taskStatus'

export function TaskDetailPage() {
  const task = useLoaderData()

  return (
    <main className="task-detail-shell">
      <header className="workspace-header">
        <Link className="brand brand--light" to={RoutePath.HOME}>
          <span className="brand__mark">T</span>
          <span>Taskline</span>
        </Link>
        <Link className="project-detail-back" to={buildProjectDetailPath(task.projectId)}>← Project workspace</Link>
      </header>
      <section className="task-detail-content">
        <div className="task-detail-number">TASK / {String(task.id).padStart(4, '0')}</div>
        <div className="task-detail-meta">
          <span className={`task-status task-status--${task.status.toLowerCase()}`}>
            {TaskStatusLabel[task.status]}
          </span>
          <span className={`task-priority task-priority--${task.priority.toLowerCase()}`}>
            {task.priority.toLowerCase()} priority
          </span>
        </div>
        <h1>{task.title}</h1>
        <p>{task.description || 'No description provided for this task.'}</p>
      </section>
    </main>
  )
}
