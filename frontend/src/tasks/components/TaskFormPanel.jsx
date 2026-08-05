import { useState } from 'react'
import { TaskConstraints } from '../constants/taskConstraints'
import { TaskPriority } from '../constants/taskPriority'
import { getTaskError } from '../utils/taskError'

function validate(values) {
  const errors = {}
  if (!values.title.trim()) errors.title = 'Enter a task title.'
  else if (values.title.trim().length > TaskConstraints.TITLE_MAX_LENGTH)
    errors.title = 'Use 255 characters or fewer.'
  if (values.description.length > TaskConstraints.DESCRIPTION_MAX_LENGTH)
    errors.description = 'Use 5,000 characters or fewer.'
  return errors
}

export function TaskFormPanel({ initialTask = null, onClose, onSubmit }) {
  const isEditing = Boolean(initialTask)
  const [values, setValues] = useState({
    title: initialTask?.title ?? '',
    description: initialTask?.description ?? '',
    priority: initialTask?.priority ?? TaskPriority.MEDIUM,
  })
  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)

  const update = (event) => {
    const { name, value } = event.target
    setValues((current) => ({ ...current, [name]: value }))
    setErrors((current) => ({ ...current, [name]: undefined }))
    setFormError('')
  }

  const close = () => {
    if (!isSubmitting) onClose()
  }

  const submit = async (event) => {
    event.preventDefault()
    const nextErrors = validate(values)
    if (Object.keys(nextErrors).length) {
      setErrors(nextErrors)
      return
    }

    setIsSubmitting(true)
    try {
      const task = {
        title: values.title.trim(),
        description: values.description.trim() || null,
        priority: values.priority,
      }
      if (isEditing) task.version = initialTask.version
      await onSubmit(task)
      onClose()
    } catch (error) {
      const parsed = getTaskError(error)
      setErrors(parsed.fields)
      setFormError(parsed.message)
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <div className="panel-backdrop" role="presentation" onMouseDown={close}>
      <section
        className="create-panel"
        role="dialog"
        aria-modal="true"
        aria-labelledby="task-form-title"
        onMouseDown={(event) => event.stopPropagation()}
      >
        <div className="create-panel__header">
          <div>
            <p className="eyebrow">{isEditing ? 'Task settings' : 'New work item'}</p>
            <h2 id="task-form-title">{isEditing ? 'Edit task' : 'Create a task'}</h2>
          </div>
          <button className="icon-button" type="button" onClick={close} aria-label="Close panel">×</button>
        </div>

        <form className="project-form" onSubmit={submit} noValidate>
          {formError && <div className="form-alert" role="alert">{formError}</div>}

          <label className="field">
            <span>Task title</span>
            <input
              autoFocus
              name="title"
              value={values.title}
              onChange={update}
              placeholder="e.g. Review release checklist"
              aria-invalid={Boolean(errors.title)}
            />
            <small className={errors.title ? '' : 'field__hint'}>
              {errors.title || 'Describe one concrete outcome.'}
            </small>
          </label>

          <label className="field">
            <span>Priority</span>
            <select name="priority" value={values.priority} onChange={update}>
              <option value={TaskPriority.LOW}>Low</option>
              <option value={TaskPriority.MEDIUM}>Medium</option>
              <option value={TaskPriority.HIGH}>High</option>
            </select>
          </label>

          <label className="field">
            <span>Description <em>Markdown · Optional</em></span>
            <textarea
              name="description"
              value={values.description}
              onChange={update}
              placeholder={'## Context\n\n- Add the work needed\n- Include acceptance criteria'}
              rows="5"
              aria-invalid={Boolean(errors.description)}
            />
            <small className={errors.description ? '' : 'field__hint'}>
              {errors.description || `Markdown supported · ${values.description.length} / 5,000`}
            </small>
          </label>

          <div className="project-form__actions">
            <button className="secondary-button" type="button" onClick={close}>Cancel</button>
            <button className="primary-button primary-button--compact" type="submit" disabled={isSubmitting}>
              {isSubmitting ? 'Saving…' : isEditing ? 'Save changes' : 'Create task'}
            </button>
          </div>
        </form>
      </section>
    </div>
  )
}
