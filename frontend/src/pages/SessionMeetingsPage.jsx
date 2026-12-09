// SessionMeetingsPage — /professor/sections/:sectionId/sessions/:sessionId/attendance: a session's class meetings,
// newest first, with their counts (FR-042, FR-043), and "Start attendance" for a date (FR-036; today by default;
// it must be on the session's weekday, inside the school year, and not in the future).
import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { listMeetings, startMeeting } from '../api/attendanceApi.js'
import { getSection } from '../api/sectionApi.js'
import PageHeader from '../components/PageHeader.jsx'
import Pager from '../components/Pager.jsx'
import { meetingDateProblem, schoolYearStart, todayInManila } from '../utils/attendance.js'
import { formatDate } from '../utils/format.js'

export default function SessionMeetingsPage() {
  const { sectionId, sessionId } = useParams()
  const navigate = useNavigate()
  const [meetings, setMeetings] = useState(null) // one page: { items, page, totalPages }
  const [page, setPage] = useState(0)
  const [isStarting, setIsStarting] = useState(false)
  const [section, setSection] = useState(null)
  const [date, setDate] = useState(todayInManila())
  const [error, setError] = useState('')

  useEffect(() => {
    listMeetings(sectionId, sessionId, page).then(setMeetings).catch((loadError) => setError(loadError.message))
  }, [sectionId, sessionId, page])

  useEffect(() => {
    getSection(sectionId).then(setSection).catch((loadError) => setError(loadError.message))
  }, [sectionId])

  async function handleStart(event) {
    event.preventDefault()
    const session = section?.sessions.find((each) => String(each.sessionId) === sessionId)
    const problem = session ? meetingDateProblem(date, session.dayOfWeek, section.schoolYear) : ''
    if (problem) {
      setError(problem)
      return
    }
    setIsStarting(true)
    try {
      const meeting = await startMeeting(sectionId, sessionId, date)
      navigate(`/professor/meetings/${meeting.meetingId}`)
    } catch (startError) {
      setError(startError.message)
      setIsStarting(false)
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
          <input id="meetingDate" type="date" value={date} min={section ? schoolYearStart(section.schoolYear) : undefined} max={todayInManila()}
            onChange={(event) => { setDate(event.target.value); setError('') }} required />
          <button type="submit" className="button-primary" disabled={isStarting}>{isStarting ? 'Starting…' : 'Start attendance'}</button>
        </form>
        {error && <p className="error-text" role="alert">{error}</p>}
        {meetings && meetings.items.length === 0 && <p className="muted">No class meetings yet.</p>}
        {meetings && meetings.items.length > 0 && (
          <ul className="item-list">
            {meetings.items.map((meeting) => (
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
        {meetings && <Pager page={meetings.page} totalPages={meetings.totalPages} onPage={setPage} />}
      </section>
    </main>
  )
}
