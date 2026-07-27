import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { ToastContext } from './ToastContext'

const TOAST_DURATION_MS = 4_000

export function ToastProvider({ children }) {
  const [toast, setToast] = useState(null)
  const timeoutRef = useRef(null)

  const dismissToast = useCallback(() => {
    clearTimeout(timeoutRef.current)
    setToast(null)
  }, [])

  const showToast = useCallback((message, tone = 'info') => {
    clearTimeout(timeoutRef.current)
    setToast({ id: Date.now(), message, tone })
    timeoutRef.current = setTimeout(() => setToast(null), TOAST_DURATION_MS)
  }, [])

  useEffect(() => () => clearTimeout(timeoutRef.current), [])

  const value = useMemo(() => ({ showToast, dismissToast }), [dismissToast, showToast])

  return (
    <ToastContext.Provider value={value}>
      {children}
      {toast && (
        <div className={`toast toast--${toast.tone}`} role="status" aria-live="polite">
          <span className="toast__mark" aria-hidden="true">!</span>
          <p>{toast.message}</p>
          <button type="button" onClick={dismissToast} aria-label="Dismiss notification">×</button>
        </div>
      )}
    </ToastContext.Provider>
  )
}
