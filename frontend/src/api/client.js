export async function apiRequest(path, options = {}) {
  const token = sessionStorage.getItem('token')

  const headers = {
    'Content-Type': 'application/json',
    ...options.headers,
  }

  if (token) {
    headers.Authorization = `Bearer ${token}`
  }

  const response = await fetch(`/api${path}`, {
    ...options,
    headers,
  })

  if (!response.ok) {
    const error = await response.json().catch(() => ({}))

    throw new Error(
      error.message || `Request failed (${response.status})`,
    )
  }

  if (response.status === 204) {
    return null
  }

  return response.json()
}