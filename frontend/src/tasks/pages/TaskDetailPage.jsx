import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { buildProjectDetailPath, RoutePath } from '../../routes/routePath'
import { taskApi } from '../api/taskApi'
import { TaskStatusLabel } from '../constants/taskStatus'
import { getTaskError } from '../utils/taskError'

export function TaskDetailPage() {
  const { taskId } = useParams()
  const [task, setTask] = useState(null)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    taskApi
      .findById(taskId)
      .then(({ data }) => {
        if (active) setTask(data)
      })
      .catch((requestError) => {
        if (active) setError(getTaskError(requestError).message)
      })
      .finally(() => {
        if (active) setIsLoading(false)
      })
    return () => {
      active = false
    }
  }, [taskId])

  if (isLoading) {
    return <main className="project-detail-state"><span className="session-loader__mark" /><p>Loading task…</p></main>
  }

  if (error || !task) {
    return (
      <main className="project-detail-state project-detail-state--error">
        <p>{error || 'Task not found.'}</p>
        <Link className="secondary-button secondary-button--link" to={RoutePath.HOME}>Back to projects</Link>
      </main>
    )
  }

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
