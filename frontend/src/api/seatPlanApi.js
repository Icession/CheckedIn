// seatPlanApi.js — a session's seat plan (FR-030 – FR-034). Every call returns the whole plan:
// { sessionId, roomName, cells: [[{ seatId, cellType, seatLabel, student }]], unassigned: [student], seatCount }
import { apiDelete, apiGet, apiPost, apiPut } from './apiClient.js'

const plan = (sectionId, sessionId) => `/api/professor/sections/${sectionId}/sessions/${sessionId}/seat-plan`

export function getSeatPlan(sectionId, sessionId) {
  return apiGet(plan(sectionId, sessionId))
}

/** FR-031 – FR-033: corner TOP_LEFT | TOP_RIGHT | BOTTOM_LEFT | BOTTOM_RIGHT (of the screen), direction ROWS | COLUMNS. */
export function autoArrange(sectionId, sessionId, corner, direction) {
  return apiPost(`${plan(sectionId, sessionId)}/auto-arrange`, { corner, direction })
}

/** FR-030, FR-034: puts a student on a seat (move, or swap with the student already there). */
export function placeStudent(sectionId, sessionId, seatId, enrollmentId) {
  return apiPut(`${plan(sectionId, sessionId)}/seats/${seatId}`, { enrollmentId })
}

/** The student on this seat goes to Unassigned. */
export function unassignSeat(sectionId, sessionId, seatId) {
  return apiDelete(`${plan(sectionId, sessionId)}/seats/${seatId}`)
}
