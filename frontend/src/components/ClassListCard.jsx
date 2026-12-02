// ClassListCard — the "Class list" card on the section page (FR-024 – FR-028): import an .xlsx (ClassListImport),
// add one student (StudentForm), and the list itself with edit and remove (ClassListTable).
// canChange is false for an archived section: the list is then read-only.
import { useCallback, useEffect, useState } from 'react'
import { addStudent, getStudents } from '../api/classListApi.js'
import ClassListImport from './ClassListImport.jsx'
import ClassListTable from './ClassListTable.jsx'
import StudentForm from './StudentForm.jsx'

export default function ClassListCard({ sectionId, canChange }) {
  const [students, setStudents] = useState(null)
  const [error, setError] = useState('')
  const [isAdding, setIsAdding] = useState(false)

  const loadStudents = useCallback(() => {
    getStudents(sectionId).then(setStudents).catch((loadError) => setError(loadError.message))
  }, [sectionId])

  useEffect(loadStudents, [loadStudents])

  async function handleAdd(student) {
    await addStudent(sectionId, student) // a refusal (e.g. the ID is already there) is shown by StudentForm
    setIsAdding(false)
    loadStudents()
  }

  return (
    <section className="card">
      <div className="card-title-row">
        <h2>Class list</h2>
        {students && <strong>{students.length} {students.length === 1 ? 'student' : 'students'}</strong>}
      </div>
      {error && <p className="error-text">{error}</p>}
      {canChange && <ClassListImport sectionId={sectionId} onSaved={loadStudents} />}
      {canChange && !isAdding && (
        <button type="button" className="button-link" onClick={() => setIsAdding(true)}>
          Add one student
        </button>
      )}
      {isAdding && <StudentForm submitLabel="Add student" onSubmit={handleAdd} onCancel={() => setIsAdding(false)} />}
      {students && (
        <ClassListTable sectionId={sectionId} students={students} canChange={canChange} onChanged={loadStudents} />
      )}
    </section>
  )
}
