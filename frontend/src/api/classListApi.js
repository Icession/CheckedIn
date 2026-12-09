// classListApi.js — a section's class list (FR-024 – FR-028): list, add, edit, remove, import an .xlsx.
import { apiDelete, apiGet, apiPost, apiPut, apiUpload } from './apiClient.js'

const students = (sectionId) => `/api/professor/sections/${sectionId}/students`

/** A blank .xlsx with the right headers (FR-028); a plain link downloads it with the session cookie. */
export const CLASS_LIST_TEMPLATE_URL = '/api/professor/class-list-template'

/**
 * One page of the class list, by last name: { items, page, size, totalItems, totalPages }, where each item is
 * { enrollmentId, studentNumber, lastName, firstName, status, linked, nameMismatch }.
 */
export function getStudents(sectionId, page = 0, size = 50) {
  return apiGet(`${students(sectionId)}?page=${page}&size=${size}`)
}

export function addStudent(sectionId, student) {
  return apiPost(students(sectionId), student)
}

export function updateStudent(sectionId, enrollmentId, student) {
  return apiPut(`${students(sectionId)}/${enrollmentId}`, student)
}

export function removeStudent(sectionId, enrollmentId) {
  return apiDelete(`${students(sectionId)}/${enrollmentId}`)
}

/** FR-024, FR-025: uploads the .xlsx; returns { rows: [{ row, problems }], validCount, skippedCount }. Saves nothing. */
export function previewClassList(sectionId, file) {
  const formData = new FormData()
  formData.append('file', file)
  return apiUpload(`${students(sectionId)}/import/preview`, formData)
}

/** FR-026: saves the valid rows of the preview (checked again by the backend); returns { added, skipped }. */
export function importClassList(sectionId, rows) {
  return apiPost(`${students(sectionId)}/import`, { rows })
}
