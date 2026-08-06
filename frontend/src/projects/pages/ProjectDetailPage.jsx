import { useState } from 'react'
import { Form, Link, useLoaderData, useNavigate, useParams, useRevalidator, useSearchParams } from 'react-router-dom'
import { RoutePath } from '../../routes/routePath'
import { MemberSection } from '../../members/components/MemberSection'
import { MarkdownContent } from '../../shared/components/MarkdownContent'
import { taskApi } from '../../tasks/api/taskApi'
import { TaskCard } from '../../tasks/components/TaskCard'
import { TaskFormPanel } from '../../tasks/components/TaskFormPanel'
import { TaskPriority } from '../../tasks/constants/taskPriority'
import { TaskStatus, TaskStatusLabel } from '../../tasks/constants/taskStatus'
import { projectApi } from '../api/projectApi'
import { DeleteProjectDialog } from '../components/DeleteProjectDialog'
import { ProjectFormPanel } from '../components/ProjectFormPanel'
import { ProjectRole } from '../constants/projectRole'
import { formatProjectDate } from '../utils/projectDate'

export function ProjectDetailPage() {
  const { projectId } = useParams()
  const navigate = useNavigate()
  const { project, taskPage, members } = useLoaderData()
  const revalidator = useRevalidator()
  const [searchParams, setSearchParams] = useSearchParams()
  const [isEditOpen, setIsEditOpen] = useState(false)
  const [isCreateTaskOpen, setIsCreateTaskOpen] = useState(false)
  const [isDeleteOpen, setIsDeleteOpen] = useState(false)

  const updateProject = async (changes) => {
    await projectApi.update(projectId, changes)
    await revalidator.revalidate()
  }

  const createTask = async (task) => {
    await taskApi.create(projectId, task)
    await revalidator.revalidate()
  }

  const deleteProject = async () => {
    await projectApi.delete(projectId)
    navigate(RoutePath.HOME, { replace: true })
  }

  const isOwner = project.role === ProjectRole.OWNER
  const canCreateTask = project.role !== ProjectRole.VIEWER
  const tasks = taskPage.content
  const hasFilters = ['keyword', 'status', 'priority'].some((key) => Boolean(searchParams.get(key)))
  const isPastLastPage = tasks.length === 0 && taskPage.totalElements > 0

  const goToPage = (page) => {
    const next = new URLSearchParams(searchParams)
    next.set('page', page)
    setSearchParams(next)
  }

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
          <MarkdownContent source={project.description || 'No description yet.'} />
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

        <MemberSection
          projectId={projectId}
          initialMembers={members}
          canManage={isOwner}
          onCurrentMemberChanged={() => revalidator.revalidate()}
        />

        <section className="task-workstream" aria-labelledby="task-workstream-title">
          <div className="task-workstream__header">
            <div>
              <p className="eyebrow">Project workstream</p>
              <h2 id="task-workstream-title">Tasks in motion</h2>
            </div>
            <span>{taskPage.totalElements} {taskPage.totalElements === 1 ? 'task' : 'tasks'}</span>
          </div>

          <Form className="task-filters" method="get" replace key={searchParams.toString()}>
            <label className="task-filters__search">
              <span>Search work</span>
              <input
                type="search"
                name="keyword"
                defaultValue={searchParams.get('keyword') ?? ''}
                placeholder="Title or description"
                maxLength="200"
              />
            </label>
            <label>
              <span>Status</span>
              <select name="status" defaultValue={searchParams.get('status') ?? ''}>
                <option value="">All statuses</option>
                {Object.values(TaskStatus).map((status) => (
                  <option key={status} value={status}>{TaskStatusLabel[status]}</option>
                ))}
              </select>
            </label>
            <label>
              <span>Priority</span>
              <select name="priority" defaultValue={searchParams.get('priority') ?? ''}>
                <option value="">All priorities</option>
                {Object.values(TaskPriority).map((priority) => (
                  <option key={priority} value={priority}>{priority.toLowerCase()}</option>
                ))}
              </select>
            </label>
            <button type="submit">Apply</button>
            {hasFilters && <button type="button" onClick={() => setSearchParams({})}>Clear</button>}
          </Form>

          {tasks.length === 0 && (
            <div className="task-empty">
              <span>00</span>
              <div>
                <h3>{isPastLastPage ? 'No tasks on this page.' : hasFilters ? 'No tasks match these filters.' : 'No tasks in this workstream.'}</h3>
                <p>{isPastLastPage ? 'Return to the previous page to continue browsing.' : hasFilters ? 'Broaden the search or clear the filters to see the full workstream.' : canCreateTask ? 'Create the first task and make the next outcome visible.' : 'Tasks created by the project team will appear here.'}</p>
              </div>
              {canCreateTask && !hasFilters && !isPastLastPage && (
                <button className="secondary-button" type="button" onClick={() => setIsCreateTaskOpen(true)}>
                  Create first task
                </button>
              )}
            </div>
          )}
          {tasks.length > 0 && (
            <div className="task-list">
              {tasks.map((task, index) => (
                <TaskCard key={task.id} task={task} index={taskPage.page * taskPage.size + index} />
              ))}
            </div>
          )}
          {taskPage.totalPages > 1 && (
            <nav className="task-pagination" aria-label="Task pages">
              <button type="button" disabled={taskPage.first} onClick={() => goToPage(taskPage.page - 1)}>Previous</button>
              <span>Page {taskPage.page + 1} of {taskPage.totalPages}</span>
              <button type="button" disabled={taskPage.last} onClick={() => goToPage(taskPage.page + 1)}>Next</button>
            </nav>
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
