import { useCallback, useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { RoutePath } from '../../routes/routePath'
import { taskApi } from '../../tasks/api/taskApi'
import { TaskCard } from '../../tasks/components/TaskCard'
import { TaskFormPanel } from '../../tasks/components/TaskFormPanel'
import { getTaskError } from '../../tasks/utils/taskError'
import { projectApi } from '../api/projectApi'
import { DeleteProjectDialog } from '../components/DeleteProjectDialog'
import { ProjectFormPanel } from '../components/ProjectFormPanel'
import { ProjectRole } from '../constants/projectRole'
import { formatProjectDate } from '../utils/projectDate'
import { getProjectError } from '../utils/projectError'

export function ProjectDetailPage() {
  const { projectId } = useParams()
  const navigate = useNavigate()
  const [project, setProject] = useState(null)
  const [tasks, setTasks] = useState([])
  const [isLoading, setIsLoading] = useState(true)
  const [areTasksLoading, setAreTasksLoading] = useState(true)
  const [loadError, setLoadError] = useState('')
  const [taskError, setTaskError] = useState('')
  const [isEditOpen, setIsEditOpen] = useState(false)
  const [isCreateTaskOpen, setIsCreateTaskOpen] = useState(false)
  const [isDeleteOpen, setIsDeleteOpen] = useState(false)

  const loadTasks = useCallback(async () => {
    setTaskError('')
    setAreTasksLoading(true)
    try {
      const { data } = await taskApi.findAll(projectId)
      setTasks(data)
    } catch (error) {
      setTaskError(getTaskError(error).message)
    } finally {
      setAreTasksLoading(false)
    }
  }, [projectId])

  useEffect(() => {
    let active = true

    projectApi
      .findById(projectId)
      .then(({ data }) => {
        if (active) setProject(data)
      })
      .catch((error) => {
        if (active) setLoadError(getProjectError(error).message)
      })
      .finally(() => {
        if (active) setIsLoading(false)
      })

    return () => {
      active = false
    }
  }, [projectId])

  useEffect(() => {
    let active = true

    taskApi
      .findAll(projectId)
      .then(({ data }) => {
        if (active) setTasks(data)
      })
      .catch((error) => {
        if (active) setTaskError(getTaskError(error).message)
      })
      .finally(() => {
        if (active) setAreTasksLoading(false)
      })

    return () => {
      active = false
    }
  }, [projectId])

  const updateProject = async (changes) => {
    const { data } = await projectApi.update(projectId, changes)
    setProject(data)
  }

  const createTask = async (task) => {
    await taskApi.create(projectId, task)
    await loadTasks()
  }

  const deleteProject = async () => {
    await projectApi.delete(projectId)
    navigate(RoutePath.HOME, { replace: true })
  }

  if (isLoading) {
    return <main className="project-detail-state"><span className="session-loader__mark" /><p>Loading project…</p></main>
  }

  if (loadError || !project) {
    return (
      <main className="project-detail-state project-detail-state--error">
        <p>{loadError || 'Project not found.'}</p>
        <Link className="secondary-button secondary-button--link" to={RoutePath.HOME}>Back to projects</Link>
      </main>
    )
  }

  const isOwner = project.role === ProjectRole.OWNER
  const canCreateTask = project.role !== ProjectRole.VIEWER

  return (
    <main className="project-detail-shell">
      <header className="project-detail-header">
        <Link className="brand brand--light" to={RoutePath.HOME}>
          <span className="brand__mark">T</span>
          <span>Taskline</span>
        </Link>
        <Link className="project-detail-back" to={RoutePath.HOME}>← All projects</Link>
      </header>

      <section className="project-detail-content">
        <div className="project-detail-hero">
          <div className="project-detail-hero__meta">
            <span className={`role-badge ${isOwner ? 'role-badge--owner' : ''}`}>
              {project.role.toLowerCase()}
            </span>
            <span>Created {formatProjectDate(project.createdAt)}</span>
          </div>
          <h1>{project.name}</h1>
          <p>{project.description || 'No description yet.'}</p>
          <div className="project-detail-actions">
            {canCreateTask && (
              <button className="primary-button primary-button--compact primary-button--light" type="button" onClick={() => setIsCreateTaskOpen(true)}>
                New task
              </button>
            )}
            {isOwner && (
              <>
                <button className="secondary-button" type="button" onClick={() => setIsEditOpen(true)}>
                  Edit project
                </button>
                <button className="text-danger-button" type="button" onClick={() => setIsDeleteOpen(true)}>
                  Delete project
                </button>
              </>
            )}
          </div>
        </div>

        <section className="task-workstream" aria-labelledby="task-workstream-title">
          <div className="task-workstream__header">
            <div>
              <p className="eyebrow">Project workstream</p>
              <h2 id="task-workstream-title">Tasks in motion</h2>
            </div>
            {!areTasksLoading && !taskError && <span>{tasks.length} {tasks.length === 1 ? 'task' : 'tasks'}</span>}
          </div>

          {areTasksLoading && (
            <div className="task-state"><span className="session-loader__mark" /><p>Loading tasks…</p></div>
          )}
          {!areTasksLoading && taskError && (
            <div className="task-state task-state--error">
              <p>{taskError}</p>
              <button className="secondary-button" type="button" onClick={loadTasks}>Try again</button>
            </div>
          )}
          {!areTasksLoading && !taskError && tasks.length === 0 && (
            <div className="task-empty">
              <span>00</span>
              <div>
                <h3>No tasks in this workstream.</h3>
                <p>{canCreateTask ? 'Create the first task and make the next outcome visible.' : 'Tasks created by the project team will appear here.'}</p>
              </div>
              {canCreateTask && (
                <button className="secondary-button" type="button" onClick={() => setIsCreateTaskOpen(true)}>
                  Create first task
                </button>
              )}
            </div>
          )}
          {!areTasksLoading && !taskError && tasks.length > 0 && (
            <div className="task-list">
              {tasks.map((task, index) => <TaskCard key={task.id} task={task} index={index} />)}
            </div>
          )}
        </section>
      </section>

      {isEditOpen && (
        <ProjectFormPanel
          eyebrow="Project settings"
          title="Edit project"
          submitLabel="Save changes"
          initialName={project.name}
          initialDescription={project.description}
          onClose={() => setIsEditOpen(false)}
          onSubmit={updateProject}
        />
      )}

      {isCreateTaskOpen && (
        <TaskFormPanel onClose={() => setIsCreateTaskOpen(false)} onSubmit={createTask} />
      )}

      {isDeleteOpen && (
        <DeleteProjectDialog
          projectName={project.name}
          onCancel={() => setIsDeleteOpen(false)}
          onConfirm={deleteProject}
        />
      )}
    </main>
  )
}
