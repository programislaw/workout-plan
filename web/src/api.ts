export interface WeekStat {
  weekStart: string; weekEnd: string
  doneCount: number; totalCount: number   // ćwiczenia wykonane / zaplanowane
  doneSets: number                        // suma serii wykonanych ćwiczeń
  doneReps: number                        // suma powtórzeń (serie × powtórzenia)
}
export interface User { id: number; name: string }
export interface DaySummary { day: string; label: string; exerciseCount: number; doneCount: number }

export const percentDone = (d: DaySummary) =>
  d.exerciseCount === 0 ? 0 : Math.round((d.doneCount / d.exerciseCount) * 100)
export interface Exercise { id: number; name: string; muscleGroup: string; icon: string; imageUrl: string | null }
export interface WorkoutEntry {
  id: number; day: string; exerciseId: number; name: string; icon: string
  muscleGroup: string; imageUrl: string | null; sets: number; reps: number; weightKg: number; done: boolean
}
export interface UpdateEntry { sets: number; reps: number; weightKg: number }
export interface CreateEntry { exerciseId: number; sets: number; reps: number; weightKg: number }

async function http<T>(path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(`/api${path}`, {
    ...init,
    headers: init?.body ? { 'Content-Type': 'application/json' } : undefined,
  })
  if (!res.ok) throw new Error(`HTTP ${res.status}`)
  return res.status === 204 ? (undefined as T) : res.json()
}

export const api = {
  users: () => http<User[]>('/users'),
  days: (userId: number, week: string) => http<DaySummary[]>(`/users/${userId}/days?week=${week}`),
  entries: (userId: number, week: string, day: string) =>
    http<WorkoutEntry[]>(`/users/${userId}/days/${day}/entries?week=${week}`),
  exercises: () => http<Exercise[]>('/exercises'),
  stats: (userId: number, to: string, weeks = 8) =>
    http<WeekStat[]>(`/users/${userId}/stats?weeks=${weeks}&to=${to}`),
  // definicja (szablon) – dotyczy wszystkich tygodni od bieżącego
  templateDays: (userId: number) => http<DaySummary[]>(`/users/${userId}/template/days`),
  templateEntries: (userId: number, day: string) =>
    http<WorkoutEntry[]>(`/users/${userId}/template/days/${day}/entries`),
  addTemplate: (userId: number, day: string, body: CreateEntry) =>
    http<WorkoutEntry>(`/users/${userId}/template/days/${day}/entries`, { method: 'POST', body: JSON.stringify(body) }),
  updateTemplate: (id: number, body: UpdateEntry) =>
    http<WorkoutEntry>(`/template/entries/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
  removeTemplate: (id: number) => http<void>(`/template/entries/${id}`, { method: 'DELETE' }),
  update: (id: number, body: UpdateEntry) =>
    http<WorkoutEntry>(`/entries/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
  setDone: (id: number, done: boolean) =>
    http<WorkoutEntry>(`/entries/${id}/done`, { method: 'PATCH', body: JSON.stringify({ done }) }),
}

export const formatKg = (v: number) => `${Number.isInteger(v) ? v : v.toFixed(1)} kg`

/** Backend zwraca nazwy SF Symbols (iOS) – tu mapujemy je na emoji. */
export const iconEmoji = (icon: string) =>
  icon === 'figure.core.training' ? '🧘' : icon === 'figure.strengthtraining.traditional' ? '🏋️' : '💪'

export const countText = (n: number) =>
  n === 0 ? 'brak ćwiczeń' : n === 1 ? '1 ćwiczenie' : n >= 2 && n <= 4 ? `${n} ćwiczenia` : `${n} ćwiczeń`
