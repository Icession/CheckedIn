// Pager — "Prev · Page 2 of 5 · Next" under a long list (layouts, a class list, a session's meetings). The backend
// sends one page at a time ({ items, page, totalPages }, pages counted from 0); onPage(n) loads page n.
// Hidden when everything fits on one page.
export default function Pager({ page, totalPages, onPage }) {
  if (totalPages <= 1) return null
  return (
    <nav className="pager" aria-label="Pages">
      <button type="button" className="button-secondary" disabled={page === 0} onClick={() => onPage(page - 1)}>
        ← Prev
      </button>
      <span className="hint-text">Page {page + 1} of {totalPages}</span>
      <button type="button" className="button-secondary" disabled={page >= totalPages - 1} onClick={() => onPage(page + 1)}>
        Next →
      </button>
    </nav>
  )
}
