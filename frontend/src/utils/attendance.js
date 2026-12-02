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

const WEEKDAYS = ['SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY']
const capitalized = (day) => day.charAt(0) + day.slice(1).toLowerCase()

/** The first day of a school year like "2026-2027" (June 1, 2026), as YYYY-MM-DD. */
export function schoolYearStart(schoolYear) {
  return `${schoolYear.slice(0, 4)}-06-01`
}

/**
 * FR-036, same rules as the server: why a meeting date (YYYY-MM-DD) can't be used, or '' if it can. It must be
 * today or earlier, inside the school year (June 1 to May 31), and on the session's day of the week.
 */
export function meetingDateProblem(date, dayOfWeek, schoolYear, today = todayInManila()) {
  if (date > today) return "Attendance can't be taken for a future date. Choose today or an earlier date."
  const firstYear = Number(schoolYear.slice(0, 4))
  if (date < schoolYearStart(schoolYear) || date > `${firstYear + 1}-05-31`) {
    return `This section is for school year ${schoolYear}. Pick a date from June 1, ${firstYear} to May 31, ${firstYear + 1}.`
  }
  const day = WEEKDAYS[new Date(`${date}T00:00:00Z`).getUTCDay()]
  if (day !== dayOfWeek) return `This session meets on ${capitalized(dayOfWeek)}s. Pick a ${capitalized(dayOfWeek)}.`
  return ''
}
