import { useEffect, useMemo, useState } from 'react'
import { api, type DaySummary, type Exercise, type User, type WorkoutEntry } from './api'
import Thumb from './Thumb'

interface Props { user: User; day: DaySummary; onClose: () => void; onAdded: (e: WorkoutEntry) => void }

/** Dodawanie do definicji: ćwiczenie trafia do tego dnia tygodnia we wszystkich tygodniach od bieżącego. */
export default function AddExercise({ user, day, onClose, onAdded }: Props) {
  const [exercises, setExercises] = useState<Exercise[]>([])
  const [search, setSearch] = useState('')
  const [selected, setSelected] = useState<Exercise | null>(null)
  const [sets, setSets] = useState(3)
  const [reps, setReps] = useState(10)
  const [weight, setWeight] = useState('')
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    api.exercises().then(setExercises).catch(() => setError('Nie udało się pobrać listy ćwiczeń.'))
  }, [])

  const groups = useMemo(() => {
    const q = search.trim().toLowerCase()
    const filtered = exercises.filter(
      (x) => !q || x.name.toLowerCase().includes(q) || x.muscleGroup.toLowerCase().includes(q),
    )
    const map = new Map<string, Exercise[]>()
    filtered.forEach((x) => map.set(x.muscleGroup, [...(map.get(x.muscleGroup) ?? []), x]))
    return [...map.entries()]
  }, [exercises, search])

  const weightValue = Number(weight.replace(',', '.'))
  const valid = weight.trim() !== '' && Number.isFinite(weightValue) && weightValue >= 0

  const save = async () => {
    if (!selected || !valid) return
    setSaving(true)
    try {
      onAdded(await api.addTemplate(user.id, day.day, { exerciseId: selected.id, sets, reps, weightKg: weightValue }))
    } catch {
      setError('Nie udało się zapisać ćwiczenia.')
      setSaving(false)
    }
  }

  return (
    <div className="overlay" onClick={onClose}>
      <div className="sheet" onClick={(e) => e.stopPropagation()}>
        <header className="bar">
          {selected
            ? <button className="link" onClick={() => setSelected(null)}>‹ Wstecz</button>
            : <button className="link" onClick={onClose}>Anuluj</button>}
          <h2>{selected ? 'Parametry' : 'Wybierz ćwiczenie'}</h2>
          <span />
        </header>
        {error && <p className="error">{error}</p>}
        {!selected ? (
          <>
            <input className="search" placeholder="Szukaj ćwiczenia" value={search}
                   onChange={(e) => setSearch(e.target.value)} />
            <div className="scroll">
              {groups.map(([group, items]) => (
                <section key={group}>
                  <h3>{group}</h3>
                  <ul className="list">
                    {items.map((x) => (
                      <li key={x.id}>
                        <button className="row" onClick={() => setSelected(x)}>
                          <span className="pick"><Thumb imageUrl={x.imageUrl} icon={x.icon} alt="" /> {x.name}</span>
                        </button>
                      </li>
                    ))}
                  </ul>
                </section>
              ))}
            </div>
          </>
        ) : (
          <form className="form" onSubmit={(e) => { e.preventDefault(); void save() }}>
            <div className="edit-top">
              <div className="edit-fields">
                <label>Serie
                  <input type="number" min={1} max={20} value={sets} onChange={(e) => setSets(Number(e.target.value))} />
                </label>
                <label>Powtórzenia
                  <input type="number" min={1} max={100} value={reps} onChange={(e) => setReps(Number(e.target.value))} />
                </label>
                <label>Ciężar (kg)
                  <input inputMode="decimal" placeholder="0" value={weight} onChange={(e) => setWeight(e.target.value)} />
                </label>
              </div>
              <Thumb imageUrl={selected.imageUrl} icon={selected.icon} alt={selected.name} />
            </div>
            <p className="edit-desc"><strong>{selected.name}</strong><br />
              <span className="sub">{selected.muscleGroup} · {day.label}, każdy tydzień od bieżącego</span></p>
            <button className="primary" disabled={!valid || saving || sets < 1 || reps < 1}>
              {saving ? 'Zapisywanie…' : 'Dodaj do planu'}
            </button>
          </form>
        )}
      </div>
    </div>
  )
}
