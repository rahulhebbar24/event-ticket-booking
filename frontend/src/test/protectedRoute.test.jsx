import { describe, it, expect } from 'vitest'
import { render, screen } from '@testing-library/react'
import { MemoryRouter, Routes, Route } from 'react-router-dom'
import ProtectedRoute from '../components/ProtectedRoute'

describe('Protected routes', () => {
  function renderRoute(session, adminOnly = false) {
    render(
      <MemoryRouter initialEntries={['/protected']}>
        <Routes>
          <Route path="/login" element={<h1>Login page</h1>} />
          <Route path="/events" element={<h1>Events page</h1>} />

          <Route
            path="/protected"
            element={
              <ProtectedRoute
                session={session}
                adminOnly={adminOnly}
              >
                <h1>Protected content</h1>
              </ProtectedRoute>
            }
          />
        </Routes>
      </MemoryRouter>,
    )
  }

  it('redirects unauthenticated users to login', () => {
    renderRoute(null)

    expect(screen.getByText('Login page')).toBeInTheDocument()
  })

  it('allows authenticated users', () => {
    renderRoute({ token: 'test-token', role: 'USER' })

    expect(
      screen.getByText('Protected content'),
    ).toBeInTheDocument()
  })

  it('prevents regular users from accessing admin pages', () => {
    renderRoute({ token: 'test-token', role: 'USER' }, true)

    expect(screen.getByText('Events page')).toBeInTheDocument()
  })

  it('allows administrators to access admin pages', () => {
    renderRoute({ token: 'test-token', role: 'ADMIN' }, true)

    expect(
      screen.getByText('Protected content'),
    ).toBeInTheDocument()
  })
})