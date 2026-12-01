/** Pomocnicze funkcje do tygodni (poniedziałek–niedziela), w czasie lokalnym przeglądarki. */
export const toIso = (d: Date) =>
  `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`

export const parseIso = (s: string) => {
  const [y, m, d] = s.split('-').map(Number)
  return new Date(y, m - 1, d)
}

export const addDays = (d: Date, n: number) => new Date(d.getFullYear(), d.getMonth(), d.getDate() + n)

export const mondayOf = (d: Date) => addDays(d, -((d.getDay() + 6) % 7))

export const currentWeek = () => toIso(mondayOf(new Date()))

export const shiftWeek = (weekIso: string, weeks: number) => toIso(addDays(parseIso(weekIso), weeks * 7))

const short = (d: Date) => `${d.getDate()}.${d.getMonth() + 1}`

/** np. „30.11 – 6.12” (z rokiem, gdy tydzień nie jest z bieżącego roku). */
export const rangeLabel = (weekIso: string) => {
  const s = parseIso(weekIso)
  const e = addDays(s, 6)
  const year = e.getFullYear() !== new Date().getFullYear() ? ` ${e.getFullYear()}` : ''
  return `${short(s)} – ${short(e)}${year}`
}

export const shortLabel = (weekIso: string) => short(parseIso(weekIso))
