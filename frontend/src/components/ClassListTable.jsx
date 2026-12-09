// ClassListTable — the students of a section, by last name (FR-028), with Edit and Remove. "Linked" means a student
// account with the same ID exists (FR-006); "Check name" means that account has a different last name (FR-007).
import { useState } from 'react'
import { removeStudent, updateStudent } from '../api/classListApi.js'
import StudentForm from './StudentForm.jsx'

export default function ClassListTable({ sectionId, students, canChange, onChanged }) {
  const [editingId, setEditingId] = useState(null)
  const [error, setError] = useState('')
  const [removingId, setRemovingId] = useState(null)

  async function handleSave(enrollmentId, student) {
    await updateStudent(sectionId, enrollmentId, student) // a refusal is shown by StudentForm
    setEditingId(null)
    onChanged()
  }

  async function handleRemove(student) {
    if (!window.confirm(`Remove ${student.lastName}, ${student.firstName} (${student.studentNumber}) from this class list? `
      + 'Their seats and attendance records in this section are deleted too.')) return
    setError('')
    setRemovingId(student.enrollmentId)
    try {
      await removeStudent(sectionId, student.enrollmentId)
      onChanged()
    } catch (removeError) {
      setError(removeError.message)
    }
    setRemovingId(null)
  }

  if (students.length === 0) {
    return <p className="muted">No students yet. Upload the class list, or add a student.</p>
  }

  return (
    <div className="table-scroll">
      {error && <p className="error-text" role="alert">{error}</p>}
      <table className="data-table">
        <thead>
          <tr><th>Student ID</th><th>Last name</th><th>First name</th><th>Account</th>{canChange && <th />}</tr>
        </thead>
        <tbody>
          {students.map((student) => editingId === student.enrollmentId ? (
            <tr key={student.enrollmentId}>
              <td colSpan={5}>
                <StudentForm initial={student} submitLabel="Save" onCancel={() => setEditingId(null)}
                  onSubmit={(changed) => handleSave(student.enrollmentId, changed)} />
              </td>
            </tr>
          ) : (
            <tr key={student.enrollmentId}>
              <td>{student.studentNumber}</td>
              <td>{student.lastName}</td>
              <td>{student.firstName}</td>
              <td>
                {student.linked ? 'Linked' : <span className="muted">Not signed in yet</span>}
                {student.nameMismatch && <span className="warning-text"> · Check name: the account has another last name</span>}
              </td>
              {canChange && (
                <td className="row-actions">
                  <button type="button" className="button-link" onClick={() => setEditingId(student.enrollmentId)}>Edit</button>
                  <button type="button" className="button-link button-link--danger" onClick={() => handleRemove(student)}
                    disabled={removingId !== null}>{removingId === student.enrollmentId ? 'Removing…' : 'Remove'}</button>
                </td>
              )}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
