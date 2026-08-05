import { useState } from 'react'
import { useToast } from '../../shared/toast/useToast'
import { getTaskError } from '../utils/taskError'

export function DeleteTaskDialog({ taskTitle, onCancel, onConfirm }) {
  const { showToast } = useToast()
  const [isDeleting, setIsDeleting] = useState(false)

  const cancel = () => {
    if (!isDeleting) onCancel()
  }

  const confirm = async () => {
    setIsDeleting(true)
    try {
      await onConfirm()
    } catch (error) {
      showToast(getTaskError(error).message, 'error')
      setIsDeleting(false)
    }
  }

  return (
    <div className="panel-backdrop panel-backdrop--center" role="presentation" onMouseDown={cancel}>
      <section
        className="confirm-dialog"
        role="alertdialog"
        aria-modal="true"
        aria-labelledby="delete-task-title"
        onMouseDown={(event) => event.stopPropagation()}
      >
        <p className="eyebrow">Permanent action</p>
        <h2 id="delete-task-title">Delete this task?</h2>
        <p><strong>{taskTitle}</strong> will be permanently removed from the project.</p>
        <div className="confirm-dialog__actions">
          <button className="secondary-button" type="button" onClick={cancel} disabled={isDeleting}>Keep task</button>
          <button className="danger-button" type="button" onClick={confirm} disabled={isDeleting}>
            {isDeleting ? 'Deleting…' : 'Delete task'}
          </button>
        </div>
      </section>
    </div>
  )
}
