// SeatPlanPage — /professor/sections/:sectionId/sessions/:sessionId/seats: one session's seat plan (FR-030 – FR-034).
// Auto-arrange from a corner (AutoArrangeForm), then fix it by hand: pick a student (on a seat or in Unassigned),
// then pick a seat to move them there, or a taken seat to swap. Every change is saved at once.
import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { autoArrange, getSeatPlan, placeStudent, unassignSeat } from '../api/seatPlanApi.js'
import AutoArrangeForm from '../components/AutoArrangeForm.jsx'
import PageHeader from '../components/PageHeader.jsx'
import SeatPlanGrid from '../components/SeatPlanGrid.jsx'
import UnassignedList from '../components/UnassignedList.jsx'

export default function SeatPlanPage() {
  const { sectionId, sessionId } = useParams()
  const [plan, setPlan] = useState(null)
  const [picked, setPicked] = useState(null) // { enrollmentId, seatId } — seatId is null for an unassigned student
  const [message, setMessage] = useState({ text: '', isError: false })
  const [isSaving, setIsSaving] = useState(false)

  useEffect(() => {
    getSeatPlan(sectionId, sessionId).then(setPlan).catch((error) => setMessage({ text: error.message, isError: true }))
  }, [sectionId, sessionId])

  // Runs a change; the backend answers with the whole new plan
  async function change(request, doneText = '') {
    setPicked(null)
    setIsSaving(true)
    try {
      setPlan(await request())
      setMessage({ text: doneText, isError: false })
    } catch (error) {
      setMessage({ text: error.message, isError: true })
    }
    setIsSaving(false)
  }

  async function handleArrange(corner, direction) {
    await change(() => autoArrange(sectionId, sessionId, corner, direction), 'Seats arranged by last name.')
  }

  function handleSeatClick(cell) {
    if (!picked) {
      if (cell.student) setPicked({ enrollmentId: cell.student.enrollmentId, seatId: cell.seatId })
      return
    }
    if (picked.seatId === cell.seatId) {
      setPicked(null)
      return
    }
    change(() => placeStudent(sectionId, sessionId, cell.seatId, picked.enrollmentId))
  }

  function handleUnassign() {
    const student = plan.cells.flat().find((cell) => cell.seatId === picked.seatId)?.student
    if (student && !window.confirm(`Take ${student.lastName}, ${student.firstName} off seat and move them to Unassigned?`)) return
    change(() => unassignSeat(sectionId, sessionId, picked.seatId))
  }

  if (!plan) {
    return (
      <main className="page">
        <PageHeader />
        {message.text ? <p className="error-text">{message.text}</p> : <p className="muted">Loading…</p>}
      </main>
    )
  }

  const seatedCount = plan.cells.flat().filter((cell) => cell.student).length
  // FR-034: students who can't get a seat because every seat is taken
  const leftOut = plan.unassigned.length - (plan.seatCount - seatedCount)
  return (
    <main className="page">
      <PageHeader />
      <Link className="back-link" to={`/professor/sections/${sectionId}`}>← Back to the section</Link>
      <section className="card">
        <div className="card-title-row">
          <h2>Seat plan · {plan.roomName}</h2>
          <strong>{seatedCount} seated · {plan.seatCount} seats</strong>
        </div>
        <AutoArrangeForm hasPlan={seatedCount > 0} onArrange={handleArrange} disabled={isSaving} />
        {leftOut > 0 && (
          <p className="notice-banner" role="status">
            {leftOut} {leftOut === 1 ? 'student does' : 'students do'} not fit: the room has only {plan.seatCount} seats.
            They stay in Unassigned below.
          </p>
        )}
        <p className="hint-text">
          {picked ? 'Now pick a seat: an empty seat moves the student there, a taken seat swaps the two.'
            : 'To move a student, pick them (on a seat or in Unassigned), then pick the new seat.'}
        </p>
        {message.text && <p className={message.isError ? 'error-text' : 'notice-text'} role="status">{message.text}</p>}
        <SeatPlanGrid cells={plan.cells} pickedSeatId={picked?.seatId} onSeatClick={handleSeatClick} disabled={isSaving} />
        {picked?.seatId && (
          <button type="button" className="button-link" disabled={isSaving}
            onClick={handleUnassign}>
            Take this student off the seat (move to Unassigned)
          </button>
        )}
      </section>
      <UnassignedList students={plan.unassigned} pickedId={picked?.seatId ? null : picked?.enrollmentId} disabled={isSaving}
        onPick={(student) => setPicked({ enrollmentId: student.enrollmentId, seatId: null })} />
    </main>
  )
}
