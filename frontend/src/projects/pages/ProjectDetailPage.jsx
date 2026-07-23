import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { RoutePath } from '../../routes/routePath'
import { projectApi } from '../api/projectApi'
import { ProjectFormPanel } from '../components/ProjectFormPanel'
import { ProjectRole } from '../constants/projectRole'
import { formatProjectDate } from '../utils/projectDate'
import { getProjectError } from '../utils/projectError'

export function ProjectDetailPage() {
  const { projectId } = useParams()
  const [project, setProject] = useState(null)
  const [isLoading, setIsLoading] = useState(true)
  const [loadError, setLoadError] = useState('')
  const [isEditOpen, setIsEditOpen] = useState(false)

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

  const updateProject = async (changes) => {
    const { data } = await projectApi.update(projectId, changes)
    setProject(data)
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
          {isOwner && (
            <button className="secondary-button" type="button" onClick={() => setIsEditOpen(true)}>
              Edit project
            </button>
          )}
        </div>

        <div className="project-detail-rhythm" aria-label="Project workspace status">
          <span>Project workspace</span>
          <div><i className="is-active" /><i /><i /></div>
          <p>Tasks will join this workstream in the next milestone.</p>
        </div>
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
    </main>
  )
}
