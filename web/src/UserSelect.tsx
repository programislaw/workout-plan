import { useEffect, useState } from 'react'
import { api, type User } from './api'
import Logo from './Logo'

export default function UserSelect({ onSelect }: { onSelect: (u: User) => void }) {
  const [users, setUsers] = useState<User[]>([])
  const [error, setError] = useState<string | null>(null)

  const load = () => api.users().then((u) => { setUsers(u); setError(null) })
    .catch(() => setError('Nie można połączyć z serwerem.'))
  useEffect(() => { void load() }, [])

  return (
    <main className="screen welcome">
      <Logo size={96} />
      <p className="sub">Kto dziś ćwiczy?</p>
      {error && <p className="error">{error} <button onClick={load}>Spróbuj ponownie</button></p>}
      <div className="users">
        {users.map((u) => (
          <button key={u.id} className="user-card" onClick={() => onSelect(u)}>
            <span className="avatar">{u.name.charAt(0)}</span>
            <strong>{u.name}</strong>
          </button>
        ))}
      </div>
    </main>
  )
}
