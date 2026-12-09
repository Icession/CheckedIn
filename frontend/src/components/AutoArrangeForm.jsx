// AutoArrangeForm — auto-arrange by last name, then first name (FR-031 – FR-033): from a corner of the room as it is
// shown on screen (the front row is at the bottom), row by row or column by column. Replaces the current plan.
import { useState } from 'react'

const CORNERS = {
  BOTTOM_LEFT: 'Bottom left (front row)',
  BOTTOM_RIGHT: 'Bottom right (front row)',
  TOP_LEFT: 'Top left (back row)',
  TOP_RIGHT: 'Top right (back row)',
}
const DIRECTIONS = { ROWS: 'Row by row', COLUMNS: 'Column by column' }

export default function AutoArrangeForm({ hasPlan, onArrange, disabled }) {
  const [corner, setCorner] = useState('BOTTOM_LEFT')
  const [direction, setDirection] = useState('ROWS')

  function handleSubmit(event) {
    event.preventDefault()
    if (hasPlan && !window.confirm('Auto-arrange replaces the current seat plan. Continue?')) return
    onArrange(corner, direction)
  }

  return (
    <form className="form auto-arrange-form" onSubmit={handleSubmit}>
      <label htmlFor="arrangeCorner">Start from (as shown on screen)</label>
      <select id="arrangeCorner" value={corner} onChange={(event) => setCorner(event.target.value)}>
        {Object.entries(CORNERS).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
      </select>
      <label htmlFor="arrangeDirection">Fill</label>
      <select id="arrangeDirection" value={direction} onChange={(event) => setDirection(event.target.value)}>
        {Object.entries(DIRECTIONS).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
      </select>
      <button type="submit" className="button-primary" disabled={disabled}>Auto-arrange by last name</button>
    </form>
  )
}
