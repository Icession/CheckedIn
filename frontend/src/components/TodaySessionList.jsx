// TodaySessionList — the professor's classes for today, earliest first (FR-016). Each one opens today's attendance
// (FR-036): the class meeting is started, or opened if it was already started.
import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { startMeeting } from '../api/attendanceApi.js'
import { todayInManila } from '../utils/attendance.js'
import { DAY_LABELS, DELIVERY_MODE_LABELS, SESSION_TYPE_LABELS, formatTimeRange } from '../utils/format.js'

export default function TodaySessionList({ today, sessions }) {
  const navigate = useNavigate()
  const [error, setError] = useState('')
  const [isOpening, setIsOpening] = useState(false)

  async function openAttendance(session) {
    setIsOpening(true)
    try {
      const meeting = await startMeeting(session.sectionId, session.sessionId, todayInManila())
      navigate(`/professor/meetings/${meeting.meetingId}`)
    } catch (startError) {
      setError(startError.message)
      setIsOpening(false)
    }
  }

  if (sessions.length === 0) {
    return <p className="muted">No classes today ({DAY_LABELS[today]}).</p>
  }

  return (
    <ul className="item-list">
      {error && <li className="error-text" role="alert">{error}</li>}
      {sessions.map((session) => (
        <li key={session.sessionId}>
          <button type="button" className="item-row item-row--button" onClick={() => openAttendance(session)} disabled={isOpening}
            aria-label={`Take attendance: ${session.subjectCode} ${session.sectionCode}`}>
            <strong>{formatTimeRange(session.startTime, session.endTime)}</strong>
            <span>
              {session.subjectCode} {session.sectionCode} · {SESSION_TYPE_LABELS[session.sessionType]}
            </span>
            <span className="hint-text">
              {DELIVERY_MODE_LABELS[session.deliveryMode]}
              {session.roomName && ` · ${session.roomName}`}
            </span>
            <span className="notice-text">Take attendance →</span>
          </button>
        </li>
      ))}
    </ul>
  )
}
