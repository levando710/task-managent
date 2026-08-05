import { useState } from 'react'
import { ProjectConstraints } from '../constants/projectConstraints'
import { getProjectError } from '../utils/projectError'

function validate(values) {
  const errors = {}
  if (!values.name.trim()) errors.name = 'Enter a project name.'
  else if (values.name.trim().length > ProjectConstraints.NAME_MAX_LENGTH)
    errors.name = 'Use 255 characters or fewer.'
  if (values.description.length > ProjectConstraints.DESCRIPTION_MAX_LENGTH)
    errors.description = 'Use 5,000 characters or fewer.'
  return errors
}

export function ProjectFormPanel({
  eyebrow,
  title,
  submitLabel,
  initialName = '',
  initialDescription = '',
  onClose,
  onSubmit,
}) {
  const [values, setValues] = useState({
    name: initialName,
    description: initialDescription ?? '',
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
      await onSubmit({
        name: values.name.trim(),
        description: values.description.trim() || null,
      })
      onClose()
    } catch (error) {
      const parsed = getProjectError(error)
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
        aria-labelledby="project-form-title"
        onMouseDown={(event) => event.stopPropagation()}
      >
        <div className="create-panel__header">
          <div>
            <p className="eyebrow">{eyebrow}</p>
            <h2 id="project-form-title">{title}</h2>
          </div>
          <button className="icon-button" type="button" onClick={close} aria-label="Close panel">
            ×
          </button>
        </div>

        <form className="project-form" onSubmit={submit} noValidate>
          {formError && <div className="form-alert" role="alert">{formError}</div>}

          <label className="field">
            <span>Project name</span>
            <input
              autoFocus
              name="name"
              value={values.name}
              onChange={update}
              placeholder="e.g. Product launch"
              aria-invalid={Boolean(errors.name)}
            />
            <small className={errors.name ? '' : 'field__hint'}>
              {errors.name || 'Make it specific enough for the team to recognize.'}
            </small>
          </label>

          <label className="field">
            <span>Description <em>Markdown · Optional</em></span>
            <textarea
              name="description"
              value={values.description}
              onChange={update}
              placeholder={'## Outcome\n\nDescribe what this project should achieve.'}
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
              {isSubmitting ? 'Saving…' : submitLabel}
            </button>
          </div>
        </form>
      </section>
    </div>
  )
}
