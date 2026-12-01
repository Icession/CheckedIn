// SessionMeetingsPage — /professor/sections/:sectionId/sessions/:sessionId/attendance: a session's class meetings,
// newest first, with their counts (FR-042, FR-043), and "Start attendance" for a date (FR-036; today by default).
import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { listMeetings, startMeeting } from '../api/attendanceApi.js'
import PageHeader from '../components/PageHeader.jsx'
import { todayInManila } from '../utils/attendance.js'
import { formatDate } from '../utils/format.js'

export default function SessionMeetingsPage() {
  const { sectionId, sessionId } = useParams()
  const navigate = useNavigate()
  const [meetings, setMeetings] = useState(null)
  const [date, setDate] = useState(todayInManila())
  const [error, setError] = useState('')

  useEffect(() => {
    listMeetings(sectionId, sessionId).then(setMeetings).catch((loadError) => setError(loadError.message))
  }, [sectionId, sessionId])

  async function handleStart(event) {
    event.preventDefault()
    try {
      const meeting = await startMeeting(sectionId, sessionId, date)
      navigate(`/professor/meetings/${meeting.meetingId}`)
    } catch (startError) {
      setError(startError.message)
    }
  }

  return (
    <main className="page">
      <PageHeader />
      <Link className="back-link" to={`/professor/sections/${sectionId}`}>← Back to the section</Link>
      <section className="card">
        <h2>Attendance</h2>
        <form className="form auto-arrange-form" onSubmit={handleStart}>
          <label htmlFor="meetingDate">Date</label>
          <input id="meetingDate" type="date" value={date} max={todayInManila()} onChange={(event) => setDate(event.target.value)} required />
          <button type="submit" className="button-primary">Start attendance</button>
        </form>
        {error && <p className="error-text" role="alert">{error}</p>}
        {meetings && meetings.length === 0 && <p className="muted">No class meetings yet.</p>}
        {meetings && meetings.length > 0 && (
          <ul className="item-list">
            {meetings.map((meeting) => (
              <li key={meeting.meetingId}>
                <Link className="item-row" to={`/professor/meetings/${meeting.meetingId}`}>
                  <strong>{formatDate(meeting.meetingDate)}</strong>
                  <span className="hint-text">
                    {meeting.noClass ? 'No Class' : `P ${meeting.present} · L ${meeting.late} · A ${meeting.absent} · E ${meeting.excused}`}
                  </span>
                </Link>
              </li>
            ))}
          </ul>
        )}
      </section>
    </main>
  )
}
