import { useState } from 'react'
import { AuthMode } from '../constants/authMode'
import { getAuthError } from '../utils/authError'

function validate(values, isRegister) {
  const errors = {}
  if (!values.email) errors.email = 'Enter your email.'
  else if (!/^\S+@\S+\.\S+$/.test(values.email)) errors.email = 'Enter a valid email address.'

  if (!values.password) errors.password = 'Enter your password.'
  else if (isRegister && values.password.length < 8)
    errors.password = 'Password must be at least 8 characters.'

  return errors
}

export function AuthForm({ mode, onSubmit }) {
  const isRegister = mode === AuthMode.REGISTER
  const [values, setValues] = useState({ email: '', password: '' })
  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [showPassword, setShowPassword] = useState(false)

  const update = (event) => {
    const { name, value } = event.target
    setValues((current) => ({ ...current, [name]: value }))
    setErrors((current) => ({ ...current, [name]: undefined }))
    setFormError('')
  }

  const submit = async (event) => {
    event.preventDefault()
    const nextErrors = validate(values, isRegister)
    if (Object.keys(nextErrors).length) {
      setErrors(nextErrors)
      return
    }

    setIsSubmitting(true)
    setFormError('')
    try {
      await onSubmit({ email: values.email.trim(), password: values.password })
    } catch (error) {
      const parsed = getAuthError(error)
      setErrors(parsed.fields)
      setFormError(parsed.message)
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <form className="auth-form" onSubmit={submit} noValidate>
      {formError && (
        <div className="form-alert" role="alert">
          <span aria-hidden="true">!</span>
          {formError}
        </div>
      )}

      <label className="field">
        <span>Email</span>
        <input
          autoComplete="email"
          autoFocus
          name="email"
          onChange={update}
          placeholder="ban@congty.vn"
          type="email"
          value={values.email}
          aria-invalid={Boolean(errors.email)}
          aria-describedby={errors.email ? 'email-error' : undefined}
        />
        {errors.email && <small id="email-error">{errors.email}</small>}
      </label>

      <label className="field">
        <span>Password</span>
        <div className="password-field">
          <input
            autoComplete={isRegister ? 'new-password' : 'current-password'}
            name="password"
            onChange={update}
            placeholder={isRegister ? 'At least 8 characters' : 'Enter your password'}
            type={showPassword ? 'text' : 'password'}
            value={values.password}
            aria-invalid={Boolean(errors.password)}
            aria-describedby={errors.password ? 'password-error' : undefined}
          />
          <button
            type="button"
            className="password-toggle"
            onClick={() => setShowPassword((visible) => !visible)}
            aria-label={showPassword ? 'Hide password' : 'Show password'}
          >
            {showPassword ? 'Hide' : 'Show'}
          </button>
        </div>
        {errors.password && <small id="password-error">{errors.password}</small>}
      </label>

      <button className="primary-button" type="submit" disabled={isSubmitting}>
        <span>{isSubmitting ? 'Working…' : isRegister ? 'Create account' : 'Sign in'}</span>
        {!isSubmitting && <span aria-hidden="true">→</span>}
      </button>
    </form>
  )
}
