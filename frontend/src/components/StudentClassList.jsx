// StudentClassList — the student's own classes (FR-059 – FR-061): subject, section, professor and status, the
// totals (lates, lates converted to absences, absence hours, hours left before being dropped), and every class
// meeting with its color-coded status, newest first.
import { useEffect, useState } from 'react'
import { getMyEnrollments } from '../api/studentApi.js'
import { STATUS_INFO } from '../utils/attendance.js'
import { formatDate, SESSION_TYPE_LABELS } from '../utils/format.js'

export default function StudentClassList() {
  const [enrollments, setEnrollments] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    getMyEnrollments().then(setEnrollments).catch((loadError) => setError(loadError.message))
  }, [])

  if (error) return <p className="error-text">{error}</p>
  if (!enrollments) return <p className="muted">Loading…</p>
  if (enrollments.length === 0) {
    return (
      <section className="card">
        <p className="muted">No classes yet. Your classes appear here once a professor adds your student ID to a class list.</p>
      </section>
    )
  }

  return enrollments.map((enrollment) => (
    <section key={enrollment.enrollmentId} className="card">
      <h2>{enrollment.subjectCode} {enrollment.sectionCode} · {enrollment.subjectTitle}</h2>
      <p className="hint-text">
        Professor {enrollment.professorName} · {enrollment.status === 'DROPPED' ? 'Dropped' : 'Active'}
      </p>
      <p className="absence-totals">
        <span>Lates: <strong>{enrollment.lates}</strong></span>
        <span>Lates counted as absences: <strong>{enrollment.latesConverted}</strong></span>
        <span>Absence hours: <strong>{enrollment.absenceHours}</strong></span>
        <span>Hours left: <strong>{enrollment.remainingHours}</strong></span>
      </p>
      {enrollment.meetings.length === 0 ? <p className="muted">No class meetings yet.</p> : (
        <ul className="meeting-chips">
          {enrollment.meetings.map((meeting) => (
            <li key={`${meeting.meetingDate}-${meeting.startTime}`}
              className={`meeting-chip ${meeting.noClass ? 'meeting-chip--no-class' : `status--${meeting.status.toLowerCase()}`}`}>
              {formatDate(meeting.meetingDate)} · {SESSION_TYPE_LABELS[meeting.sessionType]}: {meeting.noClass ? 'No Class' : STATUS_INFO[meeting.status].label}
            </li>
          ))}
        </ul>
      )}
    </section>
  ))
}
