import { useEffect, useState } from 'react'
import { apiRequest } from '../api/client'
import {
  isValidSeatCount,
  buildEventPayload,
} from '../api/adminUtils'

const emptyForm = {
  eventCode: '',
  name: '',
  venue: '',
  category: '',
  eventDateTime: '',
  ticketPrice: '',
  seatsAvailable: '',
}

export default function AdminDashboard() {
  const [events, setEvents] = useState([])
  const [form, setForm] = useState(emptyForm)
  const [editingId, setEditingId] = useState(null)
  const [seatInputs, setSeatInputs] = useState({})
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    let active = true

    apiRequest('/events/search')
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

  async function refreshEvents() {
    const data = await apiRequest('/events/search')
    setEvents(data)
  }

  function resetForm() {
    setForm(emptyForm)
    setEditingId(null)
  }

  function updateField(e) {
    const { name, value } = e.target

    setForm((previous) => ({
      ...previous,
      [name]: value,
    }))
  }

  async function performAction(action, message) {
    setError('')
    setSuccess('')
    setBusy(true)

    try {
      await action()
      setSuccess(message)

      try {
        await refreshEvents()
      } catch {
        setError('Operation completed, but the event list could not be refreshed. Reload the page.')
      }
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(false)
    }
  }

  async function handleSubmit(e) {
    e.preventDefault()

    const payload = buildEventPayload(form)

    if (
      !payload.eventCode ||
      !payload.name ||
      !payload.venue ||
      !payload.category ||
      !payload.eventDateTime ||
      form.ticketPrice === '' ||
      !Number.isFinite(payload.ticketPrice) ||
      payload.ticketPrice < 0 ||
      form.seatsAvailable === '' ||
      !Number.isInteger(payload.seatsAvailable) ||
      payload.seatsAvailable < 0 ||
      payload.seatsAvailable > 2147483647
    ) {
      setError('Please enter valid event details.')
      setSuccess('')
      return
    }

    await performAction(async () => {
      await apiRequest(
        editingId === null
          ? '/events'
          : `/events/${editingId}`,
        {
          method: editingId === null ? 'POST' : 'PUT',
          body: JSON.stringify(payload),
        },
      )

      resetForm()
    }, editingId === null
      ? 'Event created successfully!'
      : 'Event updated successfully!')
  }

  function handleEdit(event) {
    setEditingId(event.id)

    setForm({
      eventCode: event.eventCode,
      name: event.name,
      venue: event.venue,
      category: event.category,
      eventDateTime: event.eventDateTime.slice(0, 19),
      ticketPrice: String(event.ticketPrice),
      seatsAvailable: String(event.seatsAvailable),
    })

    setError('')
    setSuccess('')

    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  async function handleDelete(event) {
    if (!window.confirm(`Delete "${event.name}"?`)) {
      return
    }

    await performAction(async () => {
      await apiRequest(`/events/${event.id}`, {
        method: 'DELETE',
      })

      if (editingId === event.id) resetForm()
    }, 'Event deleted successfully!')
  }

  async function handleAddSeats(event) {
    const seats = seatInputs[event.id]

    if (!isValidSeatCount(seats)) {
      setError('Enter a positive whole number of seats.')
      setSuccess('')
      return
    }

    await performAction(async () => {
      await apiRequest(`/events/${event.id}/add-seats`, {
        method: 'POST',
        body: JSON.stringify({
          seats: Number(seats),
        }),
      })

      setSeatInputs((previous) => ({
        ...previous,
        [event.id]: '',
      }))
    }, 'Seats added successfully!')
  }

  const fields = [
    { name: 'eventCode', label: 'Event code', type: 'text' },
    { name: 'name', label: 'Event name', type: 'text' },
    { name: 'venue', label: 'Venue', type: 'text' },
    { name: 'category', label: 'Category', type: 'text' },
    {
      name: 'eventDateTime',
      label: 'Date and time',
      type: 'datetime-local',
    },
    {
      name: 'ticketPrice',
      label: 'Ticket price (₹)',
      type: 'number',
    },
    {
      name: 'seatsAvailable',
      label: 'Available seats',
      type: 'number',
    },
  ]

  const inputClass =
    'w-full rounded-lg border border-slate-300 px-3 py-2.5 focus:border-indigo-500 focus:outline-none read-only:bg-slate-100'

  return (
    <main className="mx-auto max-w-7xl px-5 py-8">

      <section className="mb-8 rounded-2xl bg-slate-950 p-8 text-white">
        <p className="font-semibold text-indigo-400">
          EVENTHUB MANAGEMENT
        </p>

        <h1 className="mt-3 text-4xl font-bold">
          Admin Dashboard
        </h1>

        <p className="mt-3 text-slate-300">
          Create and manage events, update details,
          and control ticket availability.
        </p>
      </section>

      {error && (
        <div role="alert"
          className="mb-5 rounded-lg bg-red-50 p-4 text-red-700">
          {error}
        </div>
      )}

      {success && (
        <div role="status"
          className="mb-5 rounded-lg bg-green-50 p-4 text-green-700">
          {success}
        </div>
      )}

      <section className="mb-8 rounded-xl border border-slate-200 bg-white p-6">

        <h2 className="mb-5 text-2xl font-bold">
          {editingId === null ? 'Create Event' : 'Edit Event'}
        </h2>

        <form onSubmit={handleSubmit}>

          <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">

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
                  value={form[field.name]}
                  onChange={updateField}
                  required
                  readOnly={
                    editingId !== null &&
                    field.name === 'seatsAvailable'
                  }
                  min={field.type === 'number' ? 0 : undefined}
                  step={
                    field.name === 'ticketPrice'
                      ? '0.01'
                      : field.name === 'eventDateTime' ||
                        field.name === 'seatsAvailable'
                        ? '1'
                        : undefined
                  }
                  className={inputClass}
                />
              </div>
            ))}

          </div>

          {editingId !== null && (
            <p className="mt-3 text-sm text-slate-500">
              Use Add Seats to increase ticket availability.
            </p>
          )}

          <div className="mt-6 flex flex-wrap gap-3">

            <button
              type="submit"
              disabled={busy}
              className="rounded-lg bg-indigo-600 px-6 py-3 font-semibold text-white disabled:opacity-50"
            >
              {busy
                ? 'Processing...'
                : editingId === null
                  ? 'Create Event'
                  : 'Save Changes'}
            </button>

            {editingId !== null && (
              <button
                type="button"
                disabled={busy}
                onClick={resetForm}
                className="rounded-lg border px-6 py-3"
              >
                Cancel Edit
              </button>
            )}

          </div>
        </form>
      </section>

      <div className="mb-5 flex items-center justify-between">
        <h2 className="text-2xl font-bold">Manage Events</h2>

        <span className="text-sm text-slate-500">
          {events.length} events
        </span>
      </div>

      {loading ? (
        <p>Loading events...</p>
      ) : events.length === 0 ? (
        <p className="rounded-xl border bg-white p-8 text-center">
          No events available.
        </p>
      ) : (
        <div className="grid gap-5 md:grid-cols-2 lg:grid-cols-3">

          {events.map((event) => (
            <article
              key={event.id}
              className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm"
            >
              <span className="rounded-full bg-indigo-100 px-3 py-1 text-xs font-semibold text-indigo-700">
                {event.category}
              </span>

              <h3 className="mt-3 text-xl font-bold">
                {event.name}
              </h3>

              <div className="mt-4 space-y-2 text-sm text-slate-600">
                <p>Code: {event.eventCode}</p>
                <p>Venue: {event.venue}</p>

                <p>
                  Date: {new Date(
                    event.eventDateTime,
                  ).toLocaleString('en-IN')}
                </p>

                <p>
                  Ticket price: ₹{Number(
                    event.ticketPrice,
                  ).toFixed(2)}
                </p>

                <p className="font-semibold text-green-700">
                  Available seats: {event.seatsAvailable}
                </p>
              </div>

              <div className="mt-5 flex gap-3">
                <button
                  type="button"
                  disabled={busy}
                  onClick={() => handleEdit(event)}
                  className="flex-1 rounded-lg bg-indigo-600 px-4 py-2 text-white disabled:opacity-50"
                >
                  Edit
                </button>

                <button
                  type="button"
                  disabled={busy}
                  onClick={() => handleDelete(event)}
                  className="flex-1 rounded-lg bg-red-600 px-4 py-2 text-white disabled:opacity-50"
                >
                  Delete
                </button>
              </div>

              <form
                className="mt-5 border-t pt-4"
                onSubmit={(e) => {
                  e.preventDefault()
                  handleAddSeats(event)
                }}
              >
                <label
                  htmlFor={`seats-${event.id}`}
                  className="mb-2 block text-sm font-medium"
                >
                  Additional seats
                </label>

                <div className="flex gap-2">
                  <input
                    id={`seats-${event.id}`}
                    type="number"
                    min="1"
                    step="1"
                    required
                    placeholder="50"
                    value={seatInputs[event.id] ?? ''}
                    onChange={(e) =>
                      setSeatInputs((previous) => ({
                        ...previous,
                        [event.id]: e.target.value,
                      }))
                    }
                    className="min-w-0 flex-1 rounded-lg border px-3 py-2"
                  />

                  <button
                    type="submit"
                    disabled={busy}
                    className="rounded-lg bg-green-600 px-4 py-2 text-white disabled:opacity-50"
                  >
                    Add Seats
                  </button>
                </div>
              </form>
            </article>
          ))}

        </div>
      )}

    </main>
  )
}