import { useState } from 'react'
import { useAuth } from '../../auth/hooks/useAuth'
import { ProjectRole } from '../../projects/constants/projectRole'
import { useToast } from '../../shared/toast/useToast'
import { memberApi } from '../api/memberApi'
import { getMemberError } from '../utils/memberError'

const roleLabel = {
  [ProjectRole.OWNER]: 'Owner',
  [ProjectRole.EDITOR]: 'Editor',
  [ProjectRole.VIEWER]: 'Viewer',
}

export function MemberSection({ projectId, initialMembers, canManage, onCurrentMemberChanged }) {
  const { user } = useAuth()
  const { showToast } = useToast()
  const [members, setMembers] = useState(initialMembers)
  const [email, setEmail] = useState('')
  const [role, setRole] = useState(ProjectRole.EDITOR)
  const [isAdding, setIsAdding] = useState(false)
  const [busyUserId, setBusyUserId] = useState(null)
  const [formError, setFormError] = useState('')

  const reload = async () => {
    const { data } = await memberApi.findAll(projectId)
    setMembers(data)
  }

  const addMember = async (event) => {
    event.preventDefault()
    if (!email.trim()) {
      setFormError('Enter the registered email address.')
      return
    }
    setIsAdding(true)
    setFormError('')
    try {
      await memberApi.add(projectId, { email: email.trim(), role })
      await reload()
      setEmail('')
      setRole(ProjectRole.EDITOR)
      showToast('Project member added.')
    } catch (error) {
      setFormError(getMemberError(error))
    } finally {
      setIsAdding(false)
    }
  }

  const changeRole = async (member, nextRole) => {
    setBusyUserId(member.userId)
    try {
      await memberApi.changeRole(projectId, member.userId, nextRole)
      await reload()
      showToast(`${member.email} is now ${roleLabel[nextRole].toLowerCase()}.`)
      if (String(member.userId) === String(user?.id)) await onCurrentMemberChanged()
    } catch (error) {
      showToast(getMemberError(error), 'error')
    } finally {
      setBusyUserId(null)
    }
  }

  const removeMember = async (member) => {
    setBusyUserId(member.userId)
    try {
      await memberApi.remove(projectId, member.userId)
      setMembers((current) => current.filter((item) => item.userId !== member.userId))
      showToast(`${member.email} removed from the project.`)
      if (String(member.userId) === String(user?.id)) await onCurrentMemberChanged()
    } catch (error) {
      showToast(getMemberError(error), 'error')
    } finally {
      setBusyUserId(null)
    }
  }

  return (
    <section className="member-section" aria-labelledby="member-section-title">
      <header className="member-section__header">
        <div>
          <p className="eyebrow">Project access</p>
          <h2 id="member-section-title">Team roster</h2>
        </div>
        <span>{members.length} {members.length === 1 ? 'member' : 'members'}</span>
      </header>

      {canManage && (
        <form className="member-invite" onSubmit={addMember} noValidate>
          <label>
            <span>Registered email</span>
            <input
              type="email"
              value={email}
              onChange={(event) => {
                setEmail(event.target.value)
                setFormError('')
              }}
              placeholder="teammate@example.com"
              aria-invalid={Boolean(formError)}
            />
          </label>
          <label>
            <span>Starting role</span>
            <select value={role} onChange={(event) => setRole(event.target.value)}>
              {Object.values(ProjectRole).map((value) => (
                <option key={value} value={value}>{roleLabel[value]}</option>
              ))}
            </select>
          </label>
          <button type="submit" disabled={isAdding}>{isAdding ? 'Adding…' : 'Add member'}</button>
          {formError && <p role="alert">{formError}</p>}
        </form>
      )}

      <div className="member-roster">
        {members.map((member, index) => {
          const isBusy = busyUserId === member.userId
          const isCurrentUser = String(member.userId) === String(user?.id)
          return (
            <article className="member-row" key={member.userId}>
              <span className="member-row__index" aria-hidden="true">
                {String(index + 1).padStart(2, '0')}
              </span>
              <div className="member-row__identity">
                <strong>{member.email}</strong>
                <span>{isCurrentUser ? 'You · ' : ''}Joined {new Date(member.joinedAt).toLocaleDateString()}</span>
              </div>
              <div className={`member-row__role member-row__role--${member.role.toLowerCase()}`}>
                <i aria-hidden="true" />
                <span>{roleLabel[member.role]}</span>
              </div>
              {canManage ? (
                <div className="member-row__actions">
                  <select
                    aria-label={`Role for ${member.email}`}
                    value={member.role}
                    disabled={isBusy}
                    onChange={(event) => changeRole(member, event.target.value)}
                  >
                    {Object.values(ProjectRole).map((value) => (
                      <option key={value} value={value}>{roleLabel[value]}</option>
                    ))}
                  </select>
                  <button type="button" disabled={isBusy} onClick={() => removeMember(member)}>
                    Remove
                  </button>
                </div>
              ) : (
                <span className="member-row__access">Read roster</span>
              )}
            </article>
          )
        })}
      </div>
    </section>
  )
}
