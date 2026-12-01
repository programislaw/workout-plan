import { useCallback, useEffect, useState } from 'react'
import { api, countText, percentDone, type DaySummary, type User } from './api'
import DayView, { type Mode } from './DayView'
import Logo from './Logo'
import Stats from './Stats'
import UserSelect from './UserSelect'
import { currentWeek, rangeLabel, shiftWeek } from './weeks'

export default function App() {
  const [user, setUser] = useState<User | null>(null)
  if (!user) return <UserSelect onSelect={setUser} />
  return <Plan user={user} onSwitchUser={() => setUser(null)} />
}

function Plan({ user, onSwitchUser }: { user: User; onSwitchUser: () => void }) {
  const [mode, setMode] = useState<Mode>('execution')
  const [week, setWeek] = useState(currentWeek)
  const [days, setDays] = useState<DaySummary[]>([])
  const [selected, setSelected] = useState<DaySummary | null>(null)
  const [showStats, setShowStats] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const definition = mode === 'definition'

  const load = useCallback(async () => {
    try {
      setDays(definition ? await api.templateDays(user.id) : await api.days(user.id, week))
      setError(null)
    } catch {
      setError('Nie można połączyć z serwerem.')
    }
  }, [user.id, week, definition])

  useEffect(() => { void load() }, [load])

  const isCurrent = week === currentWeek()
  const totalExercises = days.reduce((a, d) => a + d.exerciseCount, 0)

  if (showStats) {
    return (
      <Stats
        user={user}
        week={currentWeek()}
        onBack={() => setShowStats(false)}
        onPickWeek={(w) => { setMode('execution'); setWeek(w); setShowStats(false) }}
      />
    )
  }

  if (selected) {
    return (
      <DayView
        user={user}
        mode={mode}
        week={week}
        day={selected}
        onBack={() => { setSelected(null); void load() }}
      />
    )
  }

  return (
    <main className="screen">
      <header className="topbar">
        <Logo size={36} />
        <button className="who" onClick={onSwitchUser} title="Zmień użytkownika">
          <span className="avatar small">{user.name.charAt(0)}</span>{user.name} ⇄
        </button>
      </header>
      <div className="titlerow">
        <button className="results" onClick={() => setShowStats(true)}>📊 Wyniki</button>
        <h1>Plan tygodniowy</h1>
        <div className="seg" role="group" aria-label="Tryb">
          <button className={definition ? 'on' : ''} aria-pressed={definition} onClick={() => setMode('definition')}>Definicja</button>
          <button className={!definition ? 'on' : ''} aria-pressed={!definition} onClick={() => setMode('execution')}>Wykonanie</button>
        </div>
      </div>
      {definition ? (
        <p className="mode-hint">
          Definiujesz plan dla <strong>wszystkich tygodni</strong> od bieżącego. Starsze tygodnie zostają bez zmian.
        </p>
      ) : (
        <div className="weekbar">
          <button className="link" onClick={() => setWeek(shiftWeek(week, -1))} aria-label="Poprzedni tydzień">‹</button>
          <span className="week-label">
            {rangeLabel(week)}
            {!isCurrent && <button className="link small" onClick={() => setWeek(currentWeek())}>Dziś</button>}
          </span>
          <button className="link" onClick={() => setWeek(shiftWeek(week, 1))} aria-label="Następny tydzień">›</button>
        </div>
      )}
      {error && (
        <p className="error">{error} <button onClick={load}>Spróbuj ponownie</button></p>
      )}
      {!error && !definition && totalExercises === 0 && days.length > 0 && (
        <p className="empty">
          Brak ćwiczeń w tym tygodniu. Dodaj je w trybie „Definicja”
          {week < currentWeek() ? ' (starsze tygodnie nie są uzupełniane automatycznie).' : '.'}
        </p>
      )}
      <ul className="list">
        {days.map((d) => (
          <li key={d.day}>
            <button className="row" onClick={() => setSelected(d)}>
              <span className="grow">
                <strong>{d.label}</strong>
                {!definition && d.exerciseCount > 0 && (
                  <span className="bar-track" aria-hidden>
                    <span className="bar-fill" style={{ width: `${percentDone(d)}%` }} />
                  </span>
                )}
              </span>
              <span className="right">
                <span className={d.exerciseCount ? 'count active' : 'count'}>{countText(d.exerciseCount)}</span>
                {!definition && d.exerciseCount > 0 && (
                  <span className={percentDone(d) === 100 ? 'pct full' : 'pct'}>
                    {percentDone(d)}% ({d.doneCount}/{d.exerciseCount})
                  </span>
                )}
              </span>
            </button>
          </li>
        ))}
      </ul>
    </main>
  )
}
