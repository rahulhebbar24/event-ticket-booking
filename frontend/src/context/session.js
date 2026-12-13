export function getSession() {
  const token = sessionStorage.getItem('token')
  const email = sessionStorage.getItem('email')
  const role = sessionStorage.getItem('role')

  if (!token || !email || !role) {
    return null
  }

  return { token, email, role }
}

export function saveSession(session) {
  sessionStorage.setItem('token', session.token)
  sessionStorage.setItem('email', session.email)
  sessionStorage.setItem('role', session.role)

  return session
}

export function clearSession() {
  sessionStorage.removeItem('token')
  sessionStorage.removeItem('email')
  sessionStorage.removeItem('role')
}