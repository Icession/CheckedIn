// StudentStatusList — students with a status button each (FR-038): the list view for online and field sessions
// (FR-039), and the side list of students without a seat for in-person and hybrid ones (FR-040). Tapping the button
// moves to the next status. Dropped students are greyed out (FR-045) but can still be corrected.
import { STATUS_INFO } from '../utils/attendance.js'

export default function StudentStatusList({ records, statusByStudent, canChange, onTap }) {
  return (
    <ul className="status-list">
      {records.map((record) => {
        const status = statusByStudent[record.enrollmentId]
        return (
          <li key={record.enrollmentId} className={record.dropped ? 'status-list-row--dropped' : undefined}>
            <button type="button" className={`status-button status--${status.toLowerCase()}`} disabled={!canChange}
              onClick={() => onTap(record.enrollmentId)} aria-label={`${record.lastName}, ${record.firstName}: ${STATUS_INFO[status].label}`}>
              {STATUS_INFO[status].letter}
            </button>
            <span>
              {record.lastName}, {record.firstName} <span className="hint-text">{record.studentNumber}</span>
              {record.dropped && <span className="hint-text"> · Dropped</span>}
            </span>
          </li>
        )
      })}
    </ul>
  )
}
