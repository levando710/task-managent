import { useState } from 'react'
import { useToast } from '../../shared/toast/useToast'
import { getProjectError } from '../utils/projectError'

export function DeleteProjectDialog({ projectName, onCancel, onConfirm }) {
  const { showToast } = useToast()
  const [isDeleting, setIsDeleting] = useState(false)

  const cancel = () => {
    if (!isDeleting) onCancel()
  }

  const confirm = async () => {
    setIsDeleting(true)
    try {
      await onConfirm()
    } catch (requestError) {
      showToast(getProjectError(requestError).message, 'error')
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
