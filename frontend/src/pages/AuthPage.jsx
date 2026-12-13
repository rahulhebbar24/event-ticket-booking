import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { apiRequest } from '../api/client'

export default function AuthPage({ mode, onLogin }) {
  const isRegister = mode === 'register'
  const navigate = useNavigate()

  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    setLoading(true)

    try {
      const payload = isRegister
        ? { name: name.trim(), email: email.trim(), password }
        : { email: email.trim(), password }

      const result = await apiRequest(`/auth/${mode}`, {
        method: 'POST',
        body: JSON.stringify(payload),
      })

      if (isRegister) {
        navigate('/login', {
          state: { message: 'Registration successful. Please log in.' },
        })
      } else {
        onLogin(result)
        navigate('/events')
      }
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  const inputClass =
    'w-full rounded-lg border border-slate-300 px-4 py-3 outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-200'

  return (
    <main className="min-h-screen bg-slate-950 flex items-center justify-center p-5">
      <section className="w-full max-w-md rounded-2xl bg-white p-8 shadow-xl">

        <div className="mb-8 text-center">
          <h1 className="text-4xl font-bold text-indigo-600">
            EventHub
          </h1>

          <p className="mt-2 text-slate-500">
            Discover events. Create memories.
          </p>
        </div>

        <h2 className="mb-6 text-2xl font-bold text-slate-900">
          {isRegister ? 'Create your account' : 'Welcome back'}
        </h2>

        {error && (
          <div
            role="alert"
            className="mb-4 rounded-lg bg-red-50 p-3 text-red-700"
          >
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-5">

          {isRegister && (
            <div>
              <label htmlFor="name" className="mb-2 block font-medium">
                Name
              </label>

              <input
                id="name"
                value={name}
                onChange={(e) => setName(e.target.value)}
                className={inputClass}
                autoComplete="name"
                required
              />
            </div>
          )}

          <div>
            <label htmlFor="email" className="mb-2 block font-medium">
              Email
            </label>

            <input
              id="email"
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className={inputClass}
              autoComplete="email"
              required
            />
          </div>

          <div>
            <label htmlFor="password" className="mb-2 block font-medium">
              Password
            </label>

            <input
              id="password"
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className={inputClass}
              autoComplete={
                isRegister ? 'new-password' : 'current-password'
              }
              minLength={isRegister ? 8 : undefined}
              required
            />
          </div>

          <button
            type="submit"
            disabled={loading}
            className="w-full rounded-lg bg-indigo-600 py-3 font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
          >
            {loading
              ? 'Please wait...'
              : isRegister
                ? 'Register'
                : 'Login'}
          </button>
        </form>

        <p className="mt-6 text-center text-sm text-slate-600">
          {isRegister
            ? 'Already have an account? '
            : "Don't have an account? "}

          <Link
            to={isRegister ? '/login' : '/register'}
            className="font-semibold text-indigo-600 hover:underline"
          >
            {isRegister ? 'Login' : 'Register'}
          </Link>
        </p>

      </section>
    </main>
  )
}