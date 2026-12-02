// Unit tests for attendance.js (FR-038, FR-043). Node's built-in test runner. Run them with: npm test
import assert from 'node:assert/strict'
import { describe, test } from 'node:test'
import { countStatuses, meetingDateProblem, nextStatus, todayInManila } from './attendance.js'

describe('attendance statuses', () => {
  test('tapping goes Present -> Late -> Absent -> Excused -> Present', () => {
    assert.equal(nextStatus('PRESENT'), 'LATE')
    assert.equal(nextStatus('LATE'), 'ABSENT')
    assert.equal(nextStatus('ABSENT'), 'EXCUSED')
    assert.equal(nextStatus('EXCUSED'), 'PRESENT')
  })

  test('live counts of every status', () => {
    assert.deepEqual(countStatuses({ 1: 'PRESENT', 2: 'LATE', 3: 'PRESENT', 4: 'EXCUSED' }),
      { PRESENT: 2, LATE: 1, ABSENT: 0, EXCUSED: 1 })
  })

  test('today is the Philippine date, even late at night in UTC', () => {
    assert.equal(todayInManila(new Date('2026-12-01T17:30:00Z')), '2026-12-02') // 1:30 AM in Manila
  })
})

describe('meeting dates (FR-036)', () => {
  const today = '2026-12-03' // a Thursday
  test('a Thursday in the school year, up to today, is fine', () => {
    assert.equal(meetingDateProblem('2026-11-26', 'THURSDAY', '2026-2027', today), '')
    assert.equal(meetingDateProblem(today, 'THURSDAY', '2026-2027', today), '')
  })
  test('another weekday is refused', () => {
    assert.equal(meetingDateProblem('2026-11-25', 'THURSDAY', '2026-2027', today), 'This session meets on Thursdays. Pick a Thursday.')
  })
  test('a date outside the school year is refused', () => {
    assert.match(meetingDateProblem('2026-05-28', 'THURSDAY', '2026-2027', today), /June 1, 2026 to May 31, 2027/)
  })
  test('a future date is refused', () => {
    assert.match(meetingDateProblem('2026-12-10', 'THURSDAY', '2026-2027', today), /future date/)
  })
})
