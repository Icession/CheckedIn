// AttendancePage — /professor/meetings/:meetingId: one class meeting (FR-036 – FR-045). In-person and hybrid
// sessions show the seat map (tap a seat to change the status) plus a list of students without a seat; online and
// field sessions show the list only. Live counts, "No Class", and one "Save Attendance" button for every change.
import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { getMeeting, saveAttendance } from '../api/attendanceApi.js'
import PageHeader from '../components/PageHeader.jsx'
import SeatPlanGrid from '../components/SeatPlanGrid.jsx'
import StudentStatusList from '../components/StudentStatusList.jsx'
import { STATUSES, STATUS_INFO, countStatuses, nextStatus } from '../utils/attendance.js'
import { DELIVERY_MODE_LABELS, SESSION_TYPE_LABELS, formatDate, formatTimeRange } from '../utils/format.js'

// The statuses as the page edits them: enrollmentId -> status
const statusesOf = (meeting) => Object.fromEntries(meeting.records.map((record) => [record.enrollmentId, record.status]))

export default function AttendancePage() {
  const { meetingId } = useParams()
  const [meeting, setMeeting] = useState(null)
  const [statusByStudent, setStatusByStudent] = useState({})
  const [noClass, setNoClass] = useState(false)
  const [message, setMessage] = useState({ text: '', isError: false })
  const [isSaving, setIsSaving] = useState(false)

  function show(loaded) {
    setMeeting(loaded)
    setStatusByStudent(statusesOf(loaded))
    setNoClass(loaded.noClass)
  }

  useEffect(() => {
    getMeeting(meetingId).then(show).catch((error) => setMessage({ text: error.message, isError: true }))
  }, [meetingId])

  if (!meeting) {
    return (
      <main className="page">
        <PageHeader />
        {message.text ? <p className="error-text">{message.text}</p> : <p className="muted">Loading…</p>}
      </main>
    )
  }

  const canChange = !meeting.archived
  const hasChanges = noClass !== meeting.noClass
    || meeting.records.some((record) => statusByStudent[record.enrollmentId] !== record.status)
  const counts = countStatuses(statusByStudent)
  const seated = new Set((meeting.seatPlan?.cells ?? []).flat().filter((cell) => cell.student).map((cell) => cell.student.enrollmentId))
  const withoutSeat = meeting.records.filter((record) => !seated.has(record.enrollmentId))
  const recordOf = Object.fromEntries(meeting.records.map((record) => [record.enrollmentId, record]))

  function tap(enrollmentId) {
    setStatusByStudent({ ...statusByStudent, [enrollmentId]: nextStatus(statusByStudent[enrollmentId]) })
    setMessage({ text: '', isError: false })
  }

  async function handleSave() {
    setIsSaving(true)
    try {
      const records = Object.entries(statusByStudent).map(([enrollmentId, status]) => ({ enrollmentId: Number(enrollmentId), status }))
      show(await saveAttendance(meeting.meetingId, noClass, records))
      setMessage({ text: 'Attendance saved.', isError: false })
    } catch (error) {
      setMessage({ text: error.message, isError: true })
    }
    setIsSaving(false)
  }

  return (
    <main className="page">
      <PageHeader />
      <Link className="back-link" to={`/professor/sections/${meeting.sectionId}/sessions/${meeting.sessionId}/attendance`}>
        ← All meetings of this session
      </Link>
      <section className="card">
        <h2>{meeting.subjectCode} {meeting.sectionCode} · {formatDate(meeting.meetingDate)}</h2>
        <p className="hint-text">
          {SESSION_TYPE_LABELS[meeting.sessionType]} · {formatTimeRange(meeting.startTime, meeting.endTime)} · {DELIVERY_MODE_LABELS[meeting.deliveryMode]}
        </p>
        <p className="status-counts" aria-live="polite">
          {STATUSES.map((status) => (
            <span key={status} className={`status-count status--${status.toLowerCase()}`}>{STATUS_INFO[status].label}: {counts[status]}</span>
          ))}
        </p>
        <label className="no-class-option">
          <input type="checkbox" checked={noClass} disabled={!canChange || isSaving} onChange={(event) => setNoClass(event.target.checked)} />
          No Class (e.g. a holiday): this meeting is not counted
        </label>
        {meeting.seatPlan && (
          <SeatPlanGrid cells={meeting.seatPlan.cells} disabled={!canChange || noClass || isSaving}
            statusOf={(enrollmentId) => recordOf[enrollmentId] && { status: statusByStudent[enrollmentId], dropped: recordOf[enrollmentId].dropped }}
            onSeatClick={(cell) => cell.student && recordOf[cell.student.enrollmentId] && tap(cell.student.enrollmentId)} />
        )}
        {withoutSeat.length > 0 && (
          <>
            {meeting.seatPlan && <h3>Students without a seat</h3>}
            <StudentStatusList records={withoutSeat} statusByStudent={statusByStudent} canChange={canChange && !noClass && !isSaving} onTap={tap} />
          </>
        )}
        {meeting.records.length === 0 && <p className="muted">There were no active students on the class list for this meeting.</p>}
      </section>
      <div className="builder-bottom-bar">
        {canChange && (
          <button type="button" className="button-primary" onClick={handleSave} disabled={isSaving || !hasChanges}>
            {isSaving ? 'Saving…' : 'Save Attendance'}
          </button>
        )}
        {hasChanges && <span className="hint-text">Unsaved changes</span>}
        {message.text && <span className={message.isError ? 'error-text' : 'notice-text'} role="status">{message.text}</span>}
      </div>
    </main>
  )
}
