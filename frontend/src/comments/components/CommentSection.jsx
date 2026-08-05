import { useState } from 'react'
import { useToast } from '../../shared/toast/useToast'
import { commentApi } from '../api/commentApi'
import { formatCommentDate } from '../utils/commentDate'

const CONTENT_MAX_LENGTH = 5000

function getErrorMessage(error) {
  return error.response?.data?.message ?? 'The comment request could not be completed.'
}

function CommentEditor({ initialValue = '', submitLabel, onCancel, onSubmit }) {
  const [content, setContent] = useState(initialValue)
  const [error, setError] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)

  const submit = async (event) => {
    event.preventDefault()
    const normalized = content.trim()
    if (!normalized) {
      setError('Write a comment before saving.')
      return
    }
    if (normalized.length > CONTENT_MAX_LENGTH) {
      setError('Use 5,000 characters or fewer.')
      return
    }
    setIsSubmitting(true)
    try {
      await onSubmit(normalized)
    } catch (requestError) {
      setError(getErrorMessage(requestError))
      setIsSubmitting(false)
    }
  }

  return (
    <form className="comment-editor" onSubmit={submit}>
      <textarea
        autoFocus
        value={content}
        onChange={(event) => {
          setContent(event.target.value)
          setError('')
        }}
        rows="3"
        placeholder="Add context, a decision, or a useful question."
        aria-invalid={Boolean(error)}
      />
      <div className="comment-editor__footer">
        <span className={error ? 'comment-editor__error' : ''}>
          {error || `${content.length} / ${CONTENT_MAX_LENGTH}`}
        </span>
        <div>
          {onCancel && <button type="button" onClick={onCancel} disabled={isSubmitting}>Cancel</button>}
          <button className="comment-editor__submit" type="submit" disabled={isSubmitting}>
            {isSubmitting ? 'Saving...' : submitLabel}
          </button>
        </div>
      </div>
    </form>
  )
}

function CommentItem({ comment, canReply, onChanged, depth = 0 }) {
  const { showToast } = useToast()
  const [mode, setMode] = useState(null)

  const mutate = async (operation, successMessage) => {
    await operation()
    setMode(null)
    await onChanged()
    showToast(successMessage)
  }

  const deleteComment = async () => {
    try {
      await mutate(() => commentApi.delete(comment.id), 'Comment removed.')
    } catch (error) {
      showToast(getErrorMessage(error), 'error')
    }
  }

  return (
    <article className={`comment-item ${depth ? 'comment-item--reply' : ''}`}>
      <div className="comment-item__avatar" aria-hidden="true">
        {comment.authorEmail.charAt(0).toUpperCase()}
      </div>
      <div className="comment-item__body">
        <header>
          <strong>{comment.authorEmail}</strong>
          <span>{formatCommentDate(comment.createdAt)}</span>
          {comment.updatedAt !== comment.createdAt && !comment.deleted && <em>edited</em>}
        </header>

        {comment.deleted ? (
          <p className="comment-item__deleted">Comment deleted</p>
        ) : mode === 'edit' ? (
          <CommentEditor
            initialValue={comment.content}
            submitLabel="Save changes"
            onCancel={() => setMode(null)}
            onSubmit={(content) => mutate(
              () => commentApi.update(comment.id, content),
              'Comment updated.',
            )}
          />
        ) : (
          <p>{comment.content}</p>
        )}

        {!comment.deleted && mode !== 'edit' && (
          <div className="comment-item__actions">
            {canReply && <button type="button" onClick={() => setMode(mode === 'reply' ? null : 'reply')}>Reply</button>}
            {comment.canEdit && <button type="button" onClick={() => setMode('edit')}>Edit</button>}
            {comment.canDelete && <button className="is-danger" type="button" onClick={deleteComment}>Delete</button>}
          </div>
        )}

        {mode === 'reply' && (
          <CommentEditor
            submitLabel="Post reply"
            onCancel={() => setMode(null)}
            onSubmit={(content) => mutate(
              () => commentApi.reply(comment.id, content),
              'Reply posted.',
            )}
          />
        )}

        {comment.replies.length > 0 && (
          <div className="comment-replies">
            {comment.replies.map((reply) => (
              <CommentItem key={reply.id} comment={reply} canReply={false} onChanged={onChanged} depth={1} />
            ))}
          </div>
        )}
      </div>
    </article>
  )
}

export function CommentSection({ taskId, initialComments, canWrite }) {
  const { showToast } = useToast()
  const [comments, setComments] = useState(initialComments)
  const [isComposing, setIsComposing] = useState(false)

  const reload = async () => {
    const { data } = await commentApi.findAll(taskId)
    setComments(data)
  }

  const createComment = async (content) => {
    await commentApi.create(taskId, content)
    setIsComposing(false)
    await reload()
    showToast('Comment posted.')
  }

  const total = comments.reduce((count, comment) => count + 1 + comment.replies.length, 0)

  return (
    <section className="comment-section" aria-labelledby="comment-section-title">
      <header className="comment-section__header">
        <div>
          <p className="eyebrow">Discussion</p>
          <h2 id="comment-section-title">Decisions stay with the work</h2>
        </div>
        <span>{total} {total === 1 ? 'comment' : 'comments'}</span>
      </header>

      {canWrite && !isComposing && (
        <button className="comment-section__start" type="button" onClick={() => setIsComposing(true)}>
          Add a comment <span aria-hidden="true">+</span>
        </button>
      )}
      {isComposing && (
        <CommentEditor
          submitLabel="Post comment"
          onCancel={() => setIsComposing(false)}
          onSubmit={createComment}
        />
      )}

      {comments.length === 0 ? (
        <div className="comment-section__empty">
          <span aria-hidden="true">-&gt;</span>
          <p>No discussion yet. Record the first decision when the work needs context.</p>
        </div>
      ) : (
        <div className="comment-thread">
          {comments.map((comment) => (
            <CommentItem
              key={comment.id}
              comment={comment}
              canReply={canWrite && !comment.deleted}
              onChanged={reload}
            />
          ))}
        </div>
      )}
    </section>
  )
}
