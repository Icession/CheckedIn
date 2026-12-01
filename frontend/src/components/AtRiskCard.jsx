// AtRiskCard — the section's At Risk students (FR-051): 12 or more absence hours, highest first. Dropped students
// (18 hours or more, FR-050) are on the list too, marked "Dropped".
import { useEffect, useState } from 'react'
import { getAtRiskStudents } from '../api/attendanceApi.js'

export default function AtRiskCard({ sectionId }) {
  const [students, setStudents] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    getAtRiskStudents(sectionId).then(setStudents).catch((loadError) => setError(loadError.message))
  }, [sectionId])

  return (
    <section className="card">
      <h2>At Risk</h2>
      <p className="hint-text">Students with 12 or more absence hours. At 18 hours a student is dropped.</p>
      {error && <p className="error-text">{error}</p>}
      {students && students.length === 0 && <p className="muted">No student is at risk.</p>}
      {students && students.length > 0 && (
        <table className="data-table">
          <thead>
            <tr><th>Student ID</th><th>Name</th><th>Absence hours</th><th>Status</th></tr>
          </thead>
          <tbody>
            {students.map((student) => (
              <tr key={student.enrollmentId}>
                <td>{student.studentNumber}</td>
                <td>{student.lastName}, {student.firstName}</td>
                <td>{student.absenceHours}</td>
                <td>{student.status === 'DROPPED' ? 'Dropped' : 'Active'}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  )
}
