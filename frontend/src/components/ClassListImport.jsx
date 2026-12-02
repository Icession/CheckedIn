// ClassListImport — upload a class list .xlsx (FR-024), see the preview with every row's problems (FR-025), then save
// only the valid rows and see how many were added and skipped (FR-026). A blank template can be downloaded (FR-028).
import { useState } from 'react'
import { CLASS_LIST_TEMPLATE_URL, importClassList, previewClassList } from '../api/classListApi.js'

const MAX_BYTES = 5 * 1024 * 1024

export default function ClassListImport({ sectionId, onSaved }) {
  const [preview, setPreview] = useState(null)
  const [message, setMessage] = useState({ text: '', isError: false })
  const [isBusy, setIsBusy] = useState(false)

  async function handleFile(event) {
    const file = event.target.files[0]
    event.target.value = '' // the same file can be chosen again after a fix
    if (!file) return
    setPreview(null)
    if (file.size > MAX_BYTES) {
      setMessage({ text: 'The file is larger than 5 MB. Please upload a smaller class list.', isError: true })
      return
    }
    await run(async () => {
      setPreview(await previewClassList(sectionId, file))
      setMessage({ text: '', isError: false })
    })
  }

  async function handleSave() {
    await run(async () => {
      const result = await importClassList(sectionId, preview.rows.map((checked) => checked.row))
      setPreview(null)
      setMessage({ text: `${result.added} added, ${result.skipped} skipped.`, isError: false })
      onSaved()
    })
  }

  // Shows the backend's message (e.g. a missing header) instead of the preview
  async function run(step) {
    setIsBusy(true)
    try {
      await step()
    } catch (error) {
      setMessage({ text: error.message, isError: true })
    }
    setIsBusy(false)
  }

  return (
    <div className="class-list-import">
      <label htmlFor="classListFile" className="field-title">Upload class list (.xlsx, up to 5 MB)</label>
      <input id="classListFile" type="file" accept=".xlsx" onChange={handleFile} disabled={isBusy} />
      <p className="hint-text">
        Columns: Student ID, Last Name, First Name. <a href={CLASS_LIST_TEMPLATE_URL}>Download a blank template</a>
      </p>
      {message.text && (
        <p className={message.isError ? 'error-text' : 'notice-text'} role={message.isError ? 'alert' : 'status'}>
          {message.text}
        </p>
      )}
      {preview && (
        <>
          <p>
            <strong>{preview.validCount}</strong> ready to add, <strong>{preview.skippedCount}</strong> will be skipped.
          </p>
          <div className="table-scroll">
            <table className="data-table">
              <thead><tr><th>Row</th><th>Student ID</th><th>Last name</th><th>First name</th><th>Problem</th></tr></thead>
              <tbody>
                {preview.rows.map(({ row, problems }) => (
                  <tr key={row.rowNumber} className={problems.length ? 'row-invalid' : undefined}>
                    <td>{row.rowNumber}</td><td>{row.studentNumber}</td><td>{row.lastName}</td><td>{row.firstName}</td>
                    <td>{problems.join('; ') || 'OK'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="form-actions">
            <button type="button" className="button-primary" onClick={handleSave} disabled={isBusy || !preview.validCount}>
              Save {preview.validCount} {preview.validCount === 1 ? 'student' : 'students'}
            </button>
            <button type="button" className="button-link" onClick={() => setPreview(null)}>Cancel</button>
          </div>
        </>
      )}
    </div>
  )
}
