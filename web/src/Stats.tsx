import { useEffect, useState } from 'react'
import { api, type User, type WeekStat } from './api'
import { rangeLabel, shortLabel } from './weeks'

interface Props { user: User; week: string; onBack: () => void; onPickWeek: (week: string) => void }

type Metric = 'exercises' | 'sets' | 'reps'

const METRICS: Record<Metric, { tab: string; title: string; value: (s: WeekStat) => number; noun: string }> = {
  exercises: { tab: 'Ćwiczenia', title: 'Wykonane ćwiczenia w tygodniu', value: (s) => s.doneCount, noun: 'ćwiczeń' },
  sets: { tab: 'Serie', title: 'Wykonane serie w tygodniu', value: (s) => s.doneSets, noun: 'serii' },
  reps: { tab: 'Powtórzenia', title: 'Wykonane powtórzenia w tygodniu (serie × powtórzenia)', value: (s) => s.doneReps, noun: 'powtórzeń' },
}

/** Wykres słupkowy: ilość wykonanych (zaznaczonych) ćwiczeń, serii lub powtórzeń w kolejnych tygodniach. */
export default function Stats({ user, week, onBack, onPickWeek }: Props) {
  const [stats, setStats] = useState<WeekStat[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [metric, setMetric] = useState<Metric>('exercises')

  useEffect(() => {
    api.stats(user.id, week, 8).then(setStats).catch(() => setError('Nie udało się pobrać wyników.'))
  }, [user.id, week])

  const m = METRICS[metric]
  const values = (stats ?? []).map(m.value)
  const max = Math.max(1, ...values)
  const last = stats?.[stats.length - 1]
  const total = values.reduce((a, v) => a + v, 0)

  return (
    <main className="screen">
      <header className="bar">
        <button className="link" onClick={onBack}>‹ Plan</button>
        <h1>Wyniki</h1>
        <span />
      </header>
      <div className="seg metric-seg" role="group" aria-label="Wartość na wykresie">
        {(Object.keys(METRICS) as Metric[]).map((k) => (
          <button key={k} className={k === metric ? 'on' : ''} aria-pressed={k === metric} onClick={() => setMetric(k)}>
            {METRICS[k].tab}
          </button>
        ))}
      </div>
      {error && <p className="error">{error}</p>}
      {last && (
        <p className="sub center">
          Tydzień {rangeLabel(last.weekStart)}: wykonano <strong>{m.value(last)}</strong> {m.noun}
          {metric === 'exercises' && <> z {last.totalCount}</>}
        </p>
      )}
      <section className="chart card" aria-label={m.title}>
        <div className="chart-title">{m.title}</div>
        <div className="bars">
          {(stats ?? []).map((s, i) => {
            const isLast = i === (stats?.length ?? 0) - 1
            const v = m.value(s)
            return (
              <button
                key={s.weekStart}
                className={isLast ? 'bar-col current' : 'bar-col'}
                onClick={() => onPickWeek(s.weekStart)}
                title={`${rangeLabel(s.weekStart)}: ${v} ${m.noun}`}
              >
                <span className="bar-area">
                  <span className="bar-body" style={{ height: `${(v / max) * 100}%`, minHeight: v ? 4 : 2 }}>
                    <span className="bar-value">{v}</span>
                  </span>
                </span>
                <span className="bar-label">{shortLabel(s.weekStart)}</span>
              </button>
            )
          })}
        </div>
        <div className="chart-note">Etykieta pod słupkiem = poniedziałek tygodnia. Kliknij słupek, aby otworzyć ten tydzień.</div>
      </section>
      {stats && <p className="sub center">Razem w ostatnich {stats.length} tygodniach: {total} {m.noun}</p>}
    </main>
  )
}
