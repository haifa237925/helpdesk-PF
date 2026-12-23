let auth = ''
export const setAuth = (email, password) => { auth = 'Basic ' + btoa(email + ':' + password) }

export async function api(path, method = 'GET', body) {
  const res = await fetch('/api' + path, {
    method,
    headers: { Authorization: auth, 'Content-Type': 'application/json', 'X-Requested-With': 'XMLHttpRequest' },
    body: body && JSON.stringify(body)
  })
  if (!res.ok) {
    const error = await res.json().catch(() => ({}))
    throw new Error(error.message || 'Erreur ' + res.status)
  }
  const text = await res.text()
  return text ? JSON.parse(text) : null
}
