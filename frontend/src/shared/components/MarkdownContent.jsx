import { lazy, Suspense } from 'react'

const MarkdownRenderer = lazy(() => import('./MarkdownRenderer'))

export function MarkdownContent({ source, compact = false, className = '' }) {
  const classes = [
    'markdown-content',
    compact ? 'markdown-content--compact' : '',
    className,
  ].filter(Boolean).join(' ')

  return (
    <div className={classes}>
      <Suspense fallback={<span className="markdown-content__loading">Loading description…</span>}>
        <MarkdownRenderer source={source} compact={compact} />
      </Suspense>
    </div>
  )
}
