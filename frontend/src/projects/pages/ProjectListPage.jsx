import { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../../auth/hooks/useAuth'
import { RoutePath } from '../../routes/routePath'
import { projectApi } from '../api/projectApi'
import { ProjectCard } from '../components/ProjectCard'
import { ProjectFormPanel } from '../components/ProjectFormPanel'
import { getProjectError } from '../utils/projectError'

export function ProjectListPage() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [projects, setProjects] = useState([])
  const [isLoading, setIsLoading] = useState(true)
  const [loadError, setLoadError] = useState('')
  const [isCreateOpen, setIsCreateOpen] = useState(false)

  const loadProjects = useCallback(async () => {
    setLoadError('')
    try {
      const { data } = await projectApi.findMine()
      setProjects(data)
    } catch (error) {
      setLoadError(getProjectError(error).message)
    } finally {
      setIsLoading(false)
    }
  }, [])

  useEffect(() => {
    let active = true

    projectApi
      .findMine()
      .then(({ data }) => {
        if (active) setProjects(data)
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
  }, [])

  const createProject = async (project) => {
    await projectApi.create(project)
    await loadProjects()
  }

  const signOut = async () => {
    await logout()
    navigate(RoutePath.LOGIN, { replace: true })
  }

  return (
    <main className="workspace-shell">
      <header className="workspace-header">
        <div className="brand brand--light">
          <span className="brand__mark">T</span>
          <span>Taskline</span>
        </div>
        <div className="workspace-header__actions">
          <span>Account #{user?.id}</span>
          <button type="button" onClick={signOut}>Sign out</button>
        </div>
      </header>

      <section className="workspace-content">
        <div className="workspace-title">
          <div>
            <p className="eyebrow">Your workstreams</p>
            <h1>Projects in motion</h1>
            <p>Start focused, keep the next outcome visible, and let the work build momentum.</p>
          </div>
          <button className="primary-button primary-button--new" type="button" onClick={() => setIsCreateOpen(true)}>
            <span>New project</span>
            <span aria-hidden="true">＋</span>
          </button>
        </div>

        {isLoading && (
          <div className="project-state" aria-live="polite">
            <span className="session-loader__mark" aria-hidden="true" />
            <p>Loading your projects…</p>
          </div>
        )}

        {!isLoading && loadError && (
          <div className="project-state project-state--error" role="alert">
            <p>{loadError}</p>
            <button className="secondary-button" type="button" onClick={loadProjects}>Try again</button>
          </div>
        )}

        {!isLoading && !loadError && projects.length === 0 && (
          <div className="project-empty">
            <span className="project-empty__line" aria-hidden="true" />
            <p className="eyebrow">A clear starting point</p>
            <h2>Your first project begins here.</h2>
            <p>Create a workstream for the outcome you want the team to move next.</p>
            <button className="primary-button primary-button--compact" type="button" onClick={() => setIsCreateOpen(true)}>
              Create your first project
            </button>
          </div>
        )}

        {!isLoading && !loadError && projects.length > 0 && (
          <div className="project-list">
            <div className="project-list__caption">
              <span>{projects.length} {projects.length === 1 ? 'project' : 'projects'}</span>
              <span>Newest first</span>
            </div>
            {projects.map((project, index) => (
              <ProjectCard key={project.id} project={project} index={index} />
            ))}
          </div>
        )}
      </section>

      {isCreateOpen && (
        <ProjectFormPanel
          eyebrow="New workstream"
          title="Create a project"
          submitLabel="Create project"
          onClose={() => setIsCreateOpen(false)}
          onSubmit={createProject}
        />
      )}
    </main>
  )
}
