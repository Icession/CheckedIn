// attendanceApi.js — class meetings and attendance (FR-036 – FR-045).
import { apiGet, apiPost, apiPut } from './apiClient.js'

const meetings = (sectionId, sessionId) => `/api/professor/sections/${sectionId}/sessions/${sessionId}/meetings`

/** One page of meetings, newest first: { items: [{ meetingId, meetingDate, noClass, present, ... }], page, totalPages }. */
export function listMeetings(sectionId, sessionId, page = 0) {
  return apiGet(`${meetings(sectionId, sessionId)}?page=${page}`)
}

/** FR-036: starts the meeting of that date (YYYY-MM-DD), or opens it if it exists. Returns the meeting. */
export function startMeeting(sectionId, sessionId, date) {
  return apiPost(meetings(sectionId, sessionId), { date })
}

/** The meeting: its session, records (by last name) and, for in-person and hybrid sessions, the seat plan. */
export function getMeeting(meetingId) {
  return apiGet(`/api/professor/meetings/${meetingId}`)
}

/** FR-041: "Save Attendance": every status and "No Class" at once. records = [{ enrollmentId, status }]. */
export function saveAttendance(meetingId, noClass, records) {
  return apiPut(`/api/professor/meetings/${meetingId}`, { noClass, records })
}

/** FR-051: the section's students with 12 or more absence hours, highest first. */
export function getAtRiskStudents(sectionId) {
  return apiGet(`/api/professor/sections/${sectionId}/at-risk`)
}
