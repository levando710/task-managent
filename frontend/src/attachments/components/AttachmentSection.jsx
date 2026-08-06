import { useRef, useState } from 'react'
import { useToast } from '../../shared/toast/useToast'
import { getTaskError } from '../../tasks/utils/taskError'
import { attachmentApi } from '../api/attachmentApi'

const MAX_FILE_SIZE = 10 * 1024 * 1024
const allowedExtensions = ['jpg', 'jpeg', 'png', 'pdf', 'docx']

function formatSize(size) {
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / (1024 * 1024)).toFixed(1)} MB`
}

export function AttachmentSection({ taskId, initialAttachments, canWrite }) {
  const { showToast } = useToast()
  const inputRef = useRef(null)
  const [attachments, setAttachments] = useState(initialAttachments)
  const [busyId, setBusyId] = useState(null)
  const [isUploading, setIsUploading] = useState(false)

  const reload = async () => {
    const { data } = await attachmentApi.findAll(taskId)
    setAttachments(data)
  }

  const upload = async (event) => {
    const file = event.target.files?.[0]
    if (!file) return
    const extension = file.name.split('.').pop()?.toLowerCase()
    if (!allowedExtensions.includes(extension) || file.size > MAX_FILE_SIZE || file.size === 0) {
      showToast('Choose a JPG, PNG, PDF or DOCX file up to 10 MB.', 'error')
      event.target.value = ''
      return
    }
    setIsUploading(true)
    try {
      await attachmentApi.upload(taskId, file)
      await reload()
      showToast(`${file.name} attached to the task.`)
    } catch (error) {
      showToast(getTaskError(error).message, 'error')
    } finally {
      setIsUploading(false)
      if (inputRef.current) inputRef.current.value = ''
    }
  }

  const download = async (attachment) => {
    setBusyId(attachment.id)
    try {
      const { data } = await attachmentApi.download(attachment.id)
      const url = URL.createObjectURL(data)
      const link = document.createElement('a')
      link.href = url
      link.download = attachment.originalFilename
      link.click()
      URL.revokeObjectURL(url)
    } catch (error) {
      showToast(getTaskError(error).message, 'error')
    } finally {
      setBusyId(null)
    }
  }

  const remove = async (attachment) => {
    setBusyId(attachment.id)
    try {
      await attachmentApi.delete(attachment.id)
      setAttachments((current) => current.filter((item) => item.id !== attachment.id))
      showToast(`${attachment.originalFilename} removed.`)
    } catch (error) {
      showToast(getTaskError(error).message, 'error')
    } finally {
      setBusyId(null)
    }
  }

  return (
    <section className="attachment-section" aria-labelledby="attachment-section-title">
      <header className="attachment-section__header">
        <div>
          <p className="eyebrow">Task files</p>
          <h2 id="attachment-section-title">Reference material</h2>
        </div>
        <span>{attachments.length} / 5 files</span>
      </header>

      {canWrite && attachments.length < 5 && (
        <label className={`attachment-drop ${isUploading ? 'is-uploading' : ''}`}>
          <input
            ref={inputRef}
            type="file"
            accept=".jpg,.jpeg,.png,.pdf,.docx"
            disabled={isUploading}
            onChange={upload}
          />
          <span aria-hidden="true">+</span>
          <strong>{isUploading ? 'Uploading file...' : 'Attach a file'}</strong>
          <small>JPG, PNG, PDF or DOCX / 10 MB maximum</small>
        </label>
      )}

      <div className="attachment-list">
        {attachments.map((attachment, index) => (
          <article className="attachment-row" key={attachment.id}>
            <span>{String(index + 1).padStart(2, '0')}</span>
            <div>
              <strong>{attachment.originalFilename}</strong>
              <small>{formatSize(attachment.sizeBytes)} / {attachment.uploaderEmail}</small>
            </div>
            <button type="button" disabled={busyId === attachment.id} onClick={() => download(attachment)}>
              Download
            </button>
            {canWrite && (
              <button
                className="attachment-row__delete"
                type="button"
                disabled={busyId === attachment.id}
                onClick={() => remove(attachment)}
              >
                Remove
              </button>
            )}
          </article>
        ))}
        {!attachments.length && !canWrite && <p className="attachment-list__empty">No files attached yet.</p>}
      </div>
    </section>
  )
}
