import { useEffect, useState } from 'react'
import { apiRequest } from '../api/client'
import { buildSearchPath } from '../api/eventUtils'
import EventCard from '../components/EventCard'

const initialFilters = {
  name: '',
  venue: '',
  category: '',
  startDate: '',
  endDate: '',
  minPrice: '',
  maxPrice: '',
}

export default function EventsPage() {
  const [events, setEvents] = useState([])
  const [filters, setFilters] = useState(initialFilters)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true

    apiRequest('/events')
      .then((data) => {
        if (active) setEvents(data)
      })
      .catch((err) => {
        if (active) setError(err.message)
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [])

  async function loadEvents(searchFilters) {
    setLoading(true)
    setError('')

    try {
      const data = await apiRequest(
        buildSearchPath(searchFilters),
      )

      setEvents(data)
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  function updateFilter(e) {
    const { name, value } = e.target

    setFilters((previous) => ({
      ...previous,
      [name]: value,
    }))
  }

  function handleSearch(e) {
    e.preventDefault()

    const searchFilters = {
      ...filters,
      startDate: filters.startDate
        ? `${filters.startDate}T00:00:00`
        : '',
      endDate: filters.endDate
        ? `${filters.endDate}T23:59:59`
        : '',
    }

    loadEvents(searchFilters)
  }

  function handleReset() {
    setFilters(initialFilters)
    loadEvents(initialFilters)
  }

  async function handleBooking(eventId, quantity) {
    await apiRequest(`/events/${eventId}/book`, {
      method: 'POST',
      body: JSON.stringify({ tickets: quantity }),
    })

    try {
      const updated = await apiRequest(`/events/${eventId}`)

      setEvents((previous) =>
        previous.map((event) =>
          event.id === eventId ? updated : event,
        ),
      )
    } catch {
      setError(
        'Booking confirmed, but availability could not be refreshed. Please refresh the page.',
      )
    }
  }

  const inputClass =
    'w-full rounded-lg border border-slate-300 bg-white px-3 py-2.5 focus:border-indigo-500 focus:outline-none'

  const fields = [
    { name: 'name', label: 'Event name', type: 'text' },
    { name: 'venue', label: 'Venue', type: 'text' },
    { name: 'category', label: 'Category', type: 'text' },
    { name: 'startDate', label: 'From date', type: 'date' },
    { name: 'endDate', label: 'To date', type: 'date' },
    { name: 'minPrice', label: 'Minimum price', type: 'number' },
    { name: 'maxPrice', label: 'Maximum price', type: 'number' },
  ]

  return (
    <main className="mx-auto max-w-7xl px-5 py-8">

      <section className="mb-8 rounded-2xl bg-slate-950 p-8 text-white md:p-12">
        <p className="font-semibold text-indigo-400">
          YOUR NEXT EXPERIENCE STARTS HERE
        </p>

        <h1 className="mt-3 text-4xl font-bold md:text-5xl">
          Explore Events
        </h1>

        <p className="mt-4 max-w-xl text-slate-300">
          Discover exciting events, reserve your tickets,
          and make unforgettable memories.
        </p>
      </section>

      <section className="mb-8 rounded-2xl border border-slate-200 bg-white p-6">

        <h2 className="mb-5 text-xl font-bold">
          Find your next event
        </h2>

        <form onSubmit={handleSearch}>

          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">

            {fields.map((field) => (
              <div key={field.name}>
                <label
                  htmlFor={field.name}
                  className="mb-2 block text-sm font-medium"
                >
                  {field.label}
                </label>

                <input
                  id={field.name}
                  name={field.name}
                  type={field.type}
                  min={field.type === 'number' ? 0 : undefined}
                  step={field.type === 'number' ? '0.01' : undefined}
                  value={filters[field.name]}
                  onChange={updateFilter}
                  className={inputClass}
                />
              </div>
            ))}

          </div>

          <div className="mt-5 flex gap-3">

            <button
              type="submit"
              disabled={loading}
              className="rounded-lg bg-indigo-600 px-6 py-3 font-medium text-white disabled:opacity-50"
            >
              Search Events
            </button>

            <button
              type="button"
              onClick={handleReset}
              disabled={loading}
              className="rounded-lg border border-slate-300 px-6 py-3 font-medium"
            >
              Reset
            </button>

          </div>
        </form>
      </section>

      {error && (
        <div role="alert" className="mb-5 rounded-lg bg-red-50 p-4 text-red-700">
          {error}
        </div>
      )}

      <div className="mb-5 flex items-center justify-between">
        <h2 className="text-2xl font-bold">Available Events</h2>
        <span className="text-sm text-slate-500">
          {events.length} events found
        </span>
      </div>

      {loading ? (
        <p role="status" className="py-12 text-center text-slate-500">
          Loading events...
        </p>
      ) : events.length === 0 ? (
        <div className="rounded-xl border bg-white p-12 text-center">
          <h3 className="text-xl font-semibold">No events found</h3>
          <p className="mt-2 text-slate-500">
            Try adjusting your search filters.
          </p>
        </div>
      ) : (
        <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
          {events.map((event) => (
            <EventCard
              key={event.id}
              event={event}
              onBook={handleBooking}
            />
          ))}
        </div>
      )}

    </main>
  )
}