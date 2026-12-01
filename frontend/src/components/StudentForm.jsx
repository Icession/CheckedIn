// StudentForm — add or edit one student on a class list (FR-028): student ID (00-0000-000), last and first name.
// The ID format is checked here for a quick answer; the backend checks everything again (and refuses an ID that is
// already on the list). onSubmit(student) may throw; its message is shown here.
import { useState } from 'react'

const STUDENT_ID = /^\d{2}-\d{4}-\d{3}$/

export default function StudentForm({ initial, submitLabel, onSubmit, onCancel }) {
  const [student, setStudent] = useState(initial ?? { studentNumber: '', lastName: '', firstName: '' })
  const [error, setError] = useState('')
  const [isSaving, setIsSaving] = useState(false)

  function handleChange(event) {
    setStudent({ ...student, [event.target.name]: event.target.value })
    setError('')
  }

  async function handleSubmit(event) {
    event.preventDefault()
    if (!STUDENT_ID.test(student.studentNumber.trim())) {
      setError('The student ID must look like 00-0000-000, for example 22-1234-567.')
      return
    }
    setIsSaving(true)
    try {
      await onSubmit({ ...student, studentNumber: student.studentNumber.trim() })
    } catch (saveError) {
      setError(saveError.message)
      setIsSaving(false)
    }
  }

  return (
    <form className="form student-form" onSubmit={handleSubmit}>
      <label htmlFor="studentNumber">Student ID</label>
      <input id="studentNumber" name="studentNumber" placeholder="22-1234-567" value={student.studentNumber}
        onChange={handleChange} required />
      <label htmlFor="studentLastName">Last name</label>
      <input id="studentLastName" name="lastName" value={student.lastName} onChange={handleChange} required maxLength={60} />
      <label htmlFor="studentFirstName">First name</label>
      <input id="studentFirstName" name="firstName" value={student.firstName} onChange={handleChange} required maxLength={60} />
      <div className="form-actions">
        <button type="submit" className="button-primary" disabled={isSaving}>
          {isSaving ? 'Saving…' : submitLabel}
        </button>
        <button type="button" className="button-link" onClick={onCancel}>
          Cancel
        </button>
      </div>
      {error && <p className="error-text" role="alert">{error}</p>}
    </form>
  )
}
