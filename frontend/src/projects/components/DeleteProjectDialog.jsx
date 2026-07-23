import { useState } from 'react'
import { getProjectError } from '../utils/projectError'

export function DeleteProjectDialog({ projectName, onCancel, onConfirm }) {
  const [error, setError] = useState('')
  const [isDeleting, setIsDeleting] = useState(false)

  const cancel = () => {
    if (!isDeleting) onCancel()
  }

  const confirm = async () => {
    setIsDeleting(true)
    setError('')
    try {
      await onConfirm()
    } catch (requestError) {
      setError(getProjectError(requestError).message)
      setIsDeleting(false)
    }
  }

  return (
    <div className="panel-backdrop panel-backdrop--center" role="presentation" onMouseDown={cancel}>
      <section
        className="confirm-dialog"
        role="alertdialog"
        aria-modal="true"
        aria-labelledby="delete-project-title"
        onMouseDown={(event) => event.stopPropagation()}
      >
        <p className="eyebrow">Permanent action</p>
        <h2 id="delete-project-title">Delete this project?</h2>
        <p>
          <strong>{projectName}</strong> and every task inside it will be permanently removed.
        </p>
        {error && <div className="form-alert" role="alert">{error}</div>}
        <div className="confirm-dialog__actions">
          <button className="secondary-button" type="button" onClick={cancel} disabled={isDeleting}>Keep project</button>
          <button className="danger-button" type="button" onClick={confirm} disabled={isDeleting}>
            {isDeleting ? 'Deleting…' : 'Delete project'}
          </button>
        </div>
      </section>
    </div>
  )
}
