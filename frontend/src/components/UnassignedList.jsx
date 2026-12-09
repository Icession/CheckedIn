// UnassignedList — the active students without a seat in this session (FR-034), by last name. Pick one, then pick a
// seat on the plan to seat them.
export default function UnassignedList({ students, pickedId, onPick, disabled }) {
  return (
    <section className="card">
      <div className="card-title-row">
        <h2>Unassigned</h2>
        <strong>{students.length}</strong>
      </div>
      {students.length === 0 ? (
        <p className="muted">Every active student has a seat.</p>
      ) : (
        <ul className="unassigned-list">
          {students.map((student) => (
            <li key={student.enrollmentId}>
              <button type="button" className={`tool-button${student.enrollmentId === pickedId ? ' tool-button--selected' : ''}`}
                onClick={() => onPick(student)} disabled={disabled}>
                {student.lastName}, {student.firstName} · {student.studentNumber}
              </button>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
