// SeatPlanGrid — the room of a seat plan, seen from the teacher's desk like the builder (utils/layoutView.js: the
// front row at the bottom, next to the "Front of room" bar). Each seat shows its number, and the student ID and last
// name of the student on it (FR-034). Seats and workstations are buttons; the other cells only show the room.
// For attendance (FR-038), statusOf(enrollmentId) gives { status, dropped }: the seat shows the status color and
// letter, dropped students are greyed out (FR-045), and empty seats can't be tapped.
import { STATUS_INFO } from '../utils/attendance.js'
import { cellTypeInfo } from '../utils/layoutGrid.js'
import { fromScreenPosition } from '../utils/layoutView.js'

const USABLE = ['SEAT', 'WORKSTATION']

export default function SeatPlanGrid({ cells, pickedSeatId, onSeatClick, statusOf, disabled }) {
  const rowCount = cells.length
  const columnCount = cells[0]?.length ?? 0
  const screenCells = []
  for (let screenRow = 0; screenRow < rowCount; screenRow++) {
    for (let screenColumn = 0; screenColumn < columnCount; screenColumn++) {
      const { row, column } = fromScreenPosition({ row: screenRow, column: screenColumn }, rowCount, columnCount)
      screenCells.push(cells[row][column])
    }
  }

  return (
    <div className="layout-scroll">
      <div className="layout-map">
        <div className="layout-grid" style={{ gridTemplateColumns: `repeat(${columnCount}, var(--seat-plan-cell-size))` }}>
          {screenCells.map((cell) => {
            const typeClass = `layout-cell--${cell.cellType.toLowerCase().replace('_', '-')}`
            if (!USABLE.includes(cell.cellType)) {
              return <div key={cell.seatId} className={`layout-cell seat-plan-cell ${typeClass}`} title={cellTypeInfo(cell.cellType).label} />
            }
            const who = cell.student ? `${cell.student.lastName}, ${cell.student.firstName} (${cell.student.studentNumber})` : 'empty'
            const attendance = statusOf && cell.student ? statusOf(cell.student.enrollmentId) : null
            const statusClass = attendance ? ` status--${attendance.status.toLowerCase()}${attendance.dropped ? ' seat-plan-cell--dropped' : ''}` : ''
            return (
              <button key={cell.seatId} type="button" onClick={() => onSeatClick(cell)}
                disabled={disabled || (statusOf && !attendance)}
                className={`layout-cell seat-plan-cell ${typeClass}${statusClass}${cell.seatId === pickedSeatId ? ' layout-cell--selected' : ''}${cell.student ? '' : ' seat-plan-cell--empty'}`}
                aria-label={`Seat ${cell.seatLabel ?? ''}: ${who}${attendance ? `, ${STATUS_INFO[attendance.status].label}` : ''}`} title={who}>
                <span className="seat-plan-label">{attendance ? `${STATUS_INFO[attendance.status].letter} · ` : ''}{cell.seatLabel}</span>
                {cell.student && <span className="seat-plan-id">{cell.student.studentNumber}</span>}
                {cell.student && <span className="seat-plan-name">{cell.student.lastName}</span>}
              </button>
            )
          })}
        </div>
        <div className="layout-front">Front of room (board / teacher&apos;s desk)</div>
      </div>
    </div>
  )
}
