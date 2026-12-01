import { useState } from 'react'
import type { UpdateEntry, WorkoutEntry } from './api'
import Thumb from './Thumb'

interface Props {
  entry: WorkoutEntry
  save: (body: UpdateEntry) => Promise<WorkoutEntry>
  onClose: () => void
  onSaved: (e: WorkoutEntry) => void
}

export default function EditEntry({ entry, save: persist, onClose, onSaved }: Props) {
  const [sets, setSets] = useState(entry.sets)
  const [reps, setReps] = useState(entry.reps)
  const [weight, setWeight] = useState(String(entry.weightKg).replace('.', ','))
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const weightValue = Number(weight.replace(',', '.'))
  const valid = weight.trim() !== '' && Number.isFinite(weightValue) && weightValue >= 0 && sets >= 1 && reps >= 1

  const save = async () => {
    if (!valid) return
    setSaving(true)
    try {
      onSaved(await persist({ sets, reps, weightKg: weightValue }))
    } catch {
      setError('Nie udało się zapisać zmian.')
      setSaving(false)
    }
  }

  return (
    <div className="overlay" onClick={onClose}>
      <div className="sheet" onClick={(e) => e.stopPropagation()}>
        <header className="bar">
          <button className="link" onClick={onClose}>Anuluj</button>
          <h2>Edycja</h2>
          <span />
        </header>
        {error && <p className="error">{error}</p>}
        <form className="form" onSubmit={(e) => { e.preventDefault(); void save() }}>
          <div className="edit-top">
            <div className="edit-fields">
              <label>Serie
                <input type="number" min={1} max={100} value={sets} onChange={(e) => setSets(Number(e.target.value))} />
              </label>
              <label>Powtórzenia
                <input type="number" min={1} max={1000} value={reps} onChange={(e) => setReps(Number(e.target.value))} />
              </label>
              <label>Ciężar (kg)
                <input inputMode="decimal" value={weight} onChange={(e) => setWeight(e.target.value)} />
              </label>
            </div>
            <Thumb imageUrl={entry.imageUrl} icon={entry.icon} alt={entry.name} />
          </div>
          <p className="edit-desc"><strong>{entry.name}</strong><br />
            <span className="sub">{entry.muscleGroup}</span></p>
          <button className="primary" disabled={!valid || saving}>{saving ? 'Zapisywanie…' : 'Zapisz zmiany'}</button>
        </form>
      </div>
    </div>
  )
}
