// attendance.js — attendance statuses (FR-038): the tap order Present -> Late -> Absent -> Excused -> Present,
// their letters and names (colors are in styles: .status--present etc.), and the live counts (FR-043).

export const STATUSES = ['PRESENT', 'LATE', 'ABSENT', 'EXCUSED']

export const STATUS_INFO = {
  PRESENT: { letter: 'P', label: 'Present' },
  LATE: { letter: 'L', label: 'Late' },
  ABSENT: { letter: 'A', label: 'Absent' },
  EXCUSED: { letter: 'E', label: 'Excused' },
}

/** The status after one more tap. */
export function nextStatus(status) {
  return STATUSES[(STATUSES.indexOf(status) + 1) % STATUSES.length]
}

/** { PRESENT: 3, LATE: 1, ABSENT: 0, EXCUSED: 0 } for a map of enrollmentId -> status. */
export function countStatuses(statusByStudent) {
  const counts = Object.fromEntries(STATUSES.map((status) => [status, 0]))
  Object.values(statusByStudent).forEach((status) => { counts[status] += 1 })
  return counts
}

/** Today's date in the Philippines (NFR-035) as YYYY-MM-DD, whatever the computer's own time zone. */
export function todayInManila(now = new Date()) {
  return now.toLocaleDateString('en-CA', { timeZone: 'Asia/Manila' })
}
