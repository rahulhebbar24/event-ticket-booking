import { useState } from 'react'
import {
  BrowserRouter,
  Routes,
  Route,
  Navigate,
} from 'react-router-dom'

import AuthPage from './pages/AuthPage'
import ProtectedRoute from './components/ProtectedRoute'
import Navbar from './components/Navbar'

import {
  getSession,
  saveSession,
  clearSession,
} from './context/session'

function Placeholder({ title, description }) {
  return (
    <main className="mx-auto max-w-7xl px-5 py-10">
      <h1 className="text-3xl font-bold text-slate-900">
        {title}
      </h1>

      <p className="mt-3 text-slate-500">
        {description}
      </p>
    </main>
  )
}

export default function App() {
  const [session, setSession] = useState(getSession)

  function handleLogin(userSession) {
    setSession(saveSession(userSession))
  }

  function handleLogout() {
    clearSession()
    setSession(null)
  }

  return (
    <BrowserRouter>

      {session && (
        <Navbar
          session={session}
          onLogout={handleLogout}
        />
      )}

      <Routes>

        <Route
          path="/"
          element={
            <Navigate
              to={session ? '/events' : '/login'}
              replace
            />
          }
        />

        <Route
          path="/login"
          element={
            session ? (
              <Navigate to="/events" replace />
            ) : (
              <AuthPage
                key="login"
                mode="login"
                onLogin={handleLogin}
              />
            )
          }
        />

        <Route
          path="/register"
          element={
            session ? (
              <Navigate to="/events" replace />
            ) : (
              <AuthPage
                key="register"
                mode="register"
                onLogin={handleLogin}
              />
            )
          }
        />

        <Route
          path="/events"
          element={
            <ProtectedRoute session={session}>
              <Placeholder
                title="Explore Events"
                description="Discover upcoming events."
              />
            </ProtectedRoute>
          }
        />

        <Route
          path="/bookings"
          element={
            <ProtectedRoute session={session}>
              <Placeholder
                title="My Bookings"
                description="View and manage your tickets."
              />
            </ProtectedRoute>
          }
        />

        <Route
          path="/admin"
          element={
            <ProtectedRoute
              session={session}
              adminOnly
            >
              <Placeholder
                title="Admin Dashboard"
                description="Manage events and ticket availability."
              />
            </ProtectedRoute>
          }
        />

        <Route
          path="*"
          element={<Navigate to="/" replace />}
        />

      </Routes>
    </BrowserRouter>
  )
}