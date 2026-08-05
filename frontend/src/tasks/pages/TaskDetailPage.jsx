import { useState } from 'react'
import { Link, useLoaderData, useNavigate } from 'react-router-dom'
import { buildProjectDetailPath, RoutePath } from '../../routes/routePath'
import { ProjectRole } from '../../projects/constants/projectRole'
import { CommentSection } from '../../comments/components/CommentSection'
import { MarkdownContent } from '../../shared/components/MarkdownContent'
import { useToast } from '../../shared/toast/useToast'
import { taskApi } from '../api/taskApi'
import { DeleteTaskDialog } from '../components/DeleteTaskDialog'
import { TaskFormPanel } from '../components/TaskFormPanel'
import { TaskStatusLabel } from '../constants/taskStatus'
import { TaskStatusTransitions, TaskTransitionLabel } from '../constants/taskTransitions'
import { getTaskError } from '../utils/taskError'

export function TaskDetailPage() {
  const { task: loadedTask, project, comments } = useLoaderData()
  const navigate = useNavigate()
  const { showToast } = useToast()
  const [task, setTask] = useState(loadedTask)
  const [isEditOpen, setIsEditOpen] = useState(false)
  const [isDeleteOpen, setIsDeleteOpen] = useState(false)
  const [pendingStatus, setPendingStatus] = useState(null)

  const updateTask = async (changes) => {
    const { data } = await taskApi.update(task.id, changes)
    setTask(data)
    showToast('Task details updated.')
  }

  const updateStatus = async (status) => {
    setPendingStatus(status)
    try {
      const { data } = await taskApi.updateStatus(task.id, status, task.version)
      setTask(data)
      showToast(`Task moved to ${TaskStatusLabel[data.status].toLowerCase()}.`)
    } catch (error) {
      showToast(getTaskError(error).message, 'error')
    } finally {
      setPendingStatus(null)
    }
  }

  const deleteTask = async () => {
    await taskApi.delete(task.id)
    navigate(buildProjectDetailPath(task.projectId), { replace: true })
  }

  const nextStatuses = TaskStatusTransitions[task.status]
  const canWrite = project.role !== ProjectRole.VIEWER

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
        <div className="task-detail-heading">
          <div className="task-detail-number">TASK / {String(task.id).padStart(4, '0')}</div>
          <div className="task-detail-actions">
            {canWrite && (
              <>
                <button className="secondary-button" type="button" onClick={() => setIsEditOpen(true)}>Edit task</button>
                <button className="text-danger-button text-danger-button--paper" type="button" onClick={() => setIsDeleteOpen(true)}>Delete task</button>
              </>
            )}
          </div>
        </div>
        <div className="task-detail-meta">
          <span className={`task-status task-status--${task.status.toLowerCase()}`}>
            {TaskStatusLabel[task.status]}
          </span>
          <span className={`task-priority task-priority--${task.priority.toLowerCase()}`}>
            {task.priority.toLowerCase()} priority
          </span>
        </div>
        <h1>{task.title}</h1>
        <MarkdownContent source={task.description || 'No description provided for this task.'} />

        <section className="task-transition-rail" aria-labelledby="task-transition-title">
          <div>
            <p className="eyebrow">Workflow</p>
            <h2 id="task-transition-title">Move the work forward</h2>
          </div>
          <div className="task-transition-rail__current">
            <span>Current state</span>
            <strong>{TaskStatusLabel[task.status]}</strong>
          </div>
          <div className="task-transition-rail__actions">
            {canWrite ? nextStatuses.map((status) => (
              <button
                key={status}
                type="button"
                onClick={() => updateStatus(status)}
                disabled={Boolean(pendingStatus)}
              >
                {pendingStatus === status ? 'Moving…' : TaskTransitionLabel[task.status][status]}
                <span aria-hidden="true">→</span>
              </button>
            )) : <p>View-only access</p>}
          </div>
        </section>

        <CommentSection taskId={task.id} initialComments={comments} canWrite={canWrite} />
      </section>

      {isEditOpen && (
        <TaskFormPanel
          initialTask={task}
          onClose={() => setIsEditOpen(false)}
          onSubmit={updateTask}
        />
      )}
      {isDeleteOpen && (
        <DeleteTaskDialog
          taskTitle={task.title}
          onCancel={() => setIsDeleteOpen(false)}
          onConfirm={deleteTask}
        />
      )}
    </main>
  )
}
