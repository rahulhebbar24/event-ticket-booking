import { NavLink, useNavigate } from 'react-router-dom'

export default function Navbar({ session, onLogout }) {
  const navigate = useNavigate()

  function handleLogout() {
    onLogout()
    navigate('/login')
  }

  function linkClass({ isActive }) {
    return `rounded-lg px-4 py-2 text-sm font-medium ${
      isActive
        ? 'bg-indigo-600 text-white'
        : 'text-slate-300 hover:bg-slate-800'
    }`
  }

  return (
    <header className="bg-slate-950 text-white shadow-md">
      <nav className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-4 px-5 py-4">

        <NavLink
          to="/events"
          className="text-2xl font-bold text-indigo-400"
        >
          EventHub
        </NavLink>

        <div className="flex flex-wrap items-center gap-2">

          <NavLink to="/events" className={linkClass}>
            Explore Events
          </NavLink>

          <NavLink to="/bookings" className={linkClass}>
            My Bookings
          </NavLink>

          {session.role === 'ADMIN' && (
            <NavLink to="/admin" className={linkClass}>
              Admin Dashboard
            </NavLink>
          )}

        </div>

        <div className="flex flex-wrap items-center gap-3">
          <span className="text-sm text-slate-300">
            {session.email}
          </span>

          <button
            onClick={handleLogout}
            className="rounded-lg bg-red-600 px-4 py-2 text-sm font-medium hover:bg-red-700"
          >
            Logout
          </button>
        </div>

      </nav>
    </header>
  )
}