import { Link } from 'react-router-dom'
import { buildProjectDetailPath } from '../../routes/routePath'
import { MarkdownContent } from '../../shared/components/MarkdownContent'
import { ProjectRole } from '../constants/projectRole'
import { formatProjectDate } from '../utils/projectDate'

export function ProjectCard({ project, index }) {
  const isOwner = project.role === ProjectRole.OWNER

  return (
    <Link className="project-card" to={buildProjectDetailPath(project.id)}>
      <div className="project-card__index" aria-hidden="true">
        {String(index + 1).padStart(2, '0')}
      </div>
      <div className="project-card__content">
        <div className="project-card__meta">
          <span className={`role-badge ${isOwner ? 'role-badge--owner' : ''}`}>
            {project.role.toLowerCase()}
          </span>
          <time dateTime={project.createdAt}>Created {formatProjectDate(project.createdAt)}</time>
        </div>
        <h2>{project.name}</h2>
        <MarkdownContent source={project.description || 'No description yet.'} compact />
      </div>
      <span className="project-card__arrow" aria-hidden="true">→</span>
    </Link>
  )
}
