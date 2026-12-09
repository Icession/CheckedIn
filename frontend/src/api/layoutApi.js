// layoutApi.js — calls for room and laboratory layouts (Feature 3: FR-017 – FR-021).
import { apiGet, apiPost, apiPut } from './apiClient.js'

/**
 * One page of every professor's layouts whose room name contains the text (all when it is empty) (FR-021):
 * { items, page, size, totalItems, totalPages }. Pages count from 0; the backend allows up to 100 per page.
 */
export function searchLayouts(searchText, page = 0, size = 20) {
  return apiGet(`/api/professor/layouts?search=${encodeURIComponent(searchText)}&page=${page}&size=${size}`)
}

/** One layout with its whole grid: cells[row][column] = { seatId, cellType, seatLabel }. */
export function getLayout(layoutId) {
  return apiGet(`/api/professor/layouts/${layoutId}`)
}

/** Creates a layout: { roomName, roomType, rowCount, columnCount } (FR-017). */
export function createLayout(layout) {
  return apiPost('/api/professor/layouts', layout)
}

/** Saves the edited room details and grid; only the layout's creator may do this (FR-017 – FR-021). */
// FR-022: a save that removes seats with students is refused (428) until unassignSeatedStudents is true
export function saveLayout(layoutId, layout, unassignSeatedStudents = false) {
  return apiPut(`/api/professor/layouts/${layoutId}${unassignSeatedStudents ? '?unassignSeatedStudents=true' : ''}`, layout)
}
