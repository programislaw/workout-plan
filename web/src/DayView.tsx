import { useEffect, useState } from 'react'
import { api, formatKg, type DaySummary, type UpdateEntry, type User, type WorkoutEntry } from './api'
import AddExercise from './AddExercise'
import EditEntry from './EditEntry'
import Thumb from './Thumb'
import { rangeLabel } from './weeks'

export type Mode = 'definition' | 'execution'

interface Props { user: User; mode: Mode; week: string; day: DaySummary; onBack: () => void }

/**
 * Definicja: dodawanie, edycja i usuwanie ćwiczeń dnia tygodnia (dotyczy wszystkich tygodni od bieżącego).
 * Wykonanie: tylko zaznaczanie „wykonano” i zmiana serii/powtórzeń/ciężaru w konkretnym tygodniu.
 */
export default function DayView({ user, mode, week, day, onBack }: Props) {
  const definition = mode === 'definition'
  const [entries, setEntries] = useState<WorkoutEntry[]>([])
  const [adding, setAdding] = useState(false)
  const [editing, setEditing] = useState<WorkoutEntry | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    const req = definition ? api.templateEntries(user.id, day.day) : api.entries(user.id, week, day.day)
    req.then(setEntries).catch(() => setError('Nie udało się pobrać ćwiczeń.'))
  }, [user.id, week, day.day, definition])

  const remove = async (id: number) => {
    try {
      await api.removeTemplate(id)
      setEntries((es) => es.filter((e) => e.id !== id))
    } catch {
      setError('Nie udało się usunąć ćwiczenia.')
    }
  }

  const toggleDone = async (e: WorkoutEntry) => {
    try {
      const updated = await api.setDone(e.id, !e.done)
      setEntries((es) => es.map((x) => (x.id === updated.id ? updated : x)))
    } catch {
      setError('Nie udało się zmienić statusu.')
    }
  }

  const save = (id: number, body: UpdateEntry) => (definition ? api.updateTemplate(id, body) : api.update(id, body))

  const doneCount = entries.filter((e) => e.done).length

  return (
    <main className="screen">
      <header className="bar">
        <button className="link" onClick={onBack}>‹ Dni</button>
        <h1>
          {day.label}
          <span className="sub block">{definition ? 'Definicja – każdy tydzień' : rangeLabel(week)}</span>
        </h1>
        {definition
          ? <button className="link" onClick={() => setAdding(true)} aria-label="Dodaj ćwiczenie">＋ Dodaj</button>
          : <span />}
      </header>
      {!definition && entries.length > 0 && <p className="progress">Wykonano {doneCount} z {entries.length}</p>}
      {error && <p className="error">{error}</p>}
      {entries.length === 0 && !error && (
        <p className="empty">
          {definition ? 'Brak ćwiczeń. Kliknij „Dodaj”.' : 'Brak ćwiczeń. Dodaj je w trybie „Definicja”.'}
        </p>
      )}
      <ul className="list">
        {entries.map((e) => (
          <li key={e.id} className={e.done ? 'entry done' : 'entry'}>
            {!definition && (
              <input type="checkbox" className="check" checked={e.done} onChange={() => toggleDone(e)}
                     aria-label={`Wykonano: ${e.name}`} />
            )}
            <button className="entry-main" onClick={() => setEditing(e)} aria-label={`Edytuj ${e.name}`}>
              <Thumb imageUrl={e.imageUrl} icon={e.icon} alt="" />
              <span className="grow">
                <strong>{e.name}</strong>
                <span className="sub block">{e.sets} × {e.reps} powt. · {formatKg(e.weightKg)}</span>
              </span>
              <span className="chev">›</span>
            </button>
            {definition && (
              <button className="danger" onClick={() => remove(e.id)} aria-label={`Usuń ${e.name}`}>🗑</button>
            )}
          </li>
        ))}
      </ul>
      {editing && (
        <EditEntry
          entry={editing}
          save={(body) => save(editing.id, body)}
          onClose={() => setEditing(null)}
          onSaved={(u) => { setEntries((es) => es.map((x) => (x.id === u.id ? u : x))); setEditing(null) }}
        />
      )}
      {adding && (
        <AddExercise
          user={user}
          day={day}
          onClose={() => setAdding(false)}
          onAdded={(e) => { setEntries((es) => [...es, e]); setAdding(false) }}
        />
      )}
    </main>
  )
}
