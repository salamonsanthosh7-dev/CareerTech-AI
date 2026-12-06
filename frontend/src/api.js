import { auth } from './firebase'

const BASE = import.meta.env.VITE_API_URL || 'http://localhost:8080'

export async function api(path, options = {}) {
  const headers = new Headers(options.headers || {})
  const user = auth.currentUser
  if (user) {
    const token = await user.getIdToken()
    headers.set('Authorization', `Bearer ${token}`)
  }
  const res = await fetch(`${BASE}/api${path}`, { ...options, headers })
  const data = await res.json().catch(() => ({ error: 'Invalid server response' }))
  if (!res.ok) throw new Error(data.error || data.message || `Request failed (${res.status})`)
  return data
}

export const json = (body) => ({
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify(body)
})
