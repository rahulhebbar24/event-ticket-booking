import { useState } from 'react'
import {
  BrowserRouter,
  Routes,
  Route,
  Navigate,
} from 'react-router-dom'

import AuthPage from './pages/AuthPage'
import EventsPage from './pages/EventsPage'
import MyBookingsPage from './pages/MyBookingsPage'
import AdminDashboard from './pages/AdminDashboard'
import ProtectedRoute from './components/ProtectedRoute'
import Navbar from './components/Navbar'

import {
  getSession,
  saveSession,
  clearSession,
} from './context/session'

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
              <EventsPage />
            </ProtectedRoute>
          }
        />

        <Route
          path="/bookings"
          element={
            <ProtectedRoute session={session}>
              <MyBookingsPage />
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
              <AdminDashboard />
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