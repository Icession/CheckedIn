// studentApi.js — calls for the student side (Feature 9: the student's attendance page).
import { apiGet } from './apiClient.js'

/** The student's dashboard: { firstName, lastName, studentNumber }. */
export function getStudentDashboard() {
  return apiGet('/api/student/dashboard')
}

/** FR-059 – FR-061: the student's classes, each with its meetings, lates and absence hours. */
export function getMyEnrollments() {
  return apiGet('/api/student/dashboard/enrollments')
}
