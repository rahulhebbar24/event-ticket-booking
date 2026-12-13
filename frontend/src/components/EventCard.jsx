import { useState } from 'react'
import {
  canBookEvent,
  isValidQuantity,
} from '../api/eventUtils'

export default function EventCard({ event, onBook }) {
  const [quantity, setQuantity] = useState(1)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')

  const bookable = canBookEvent(event)

  async function handleBooking(e) {
    e.preventDefault()
    setError('')
    setSuccess('')

    if (
      !bookable ||
      !isValidQuantity(quantity, event.seatsAvailable)
    ) {
      setError('Please enter a valid ticket quantity.')
      return
    }

    setLoading(true)

    try {
      await onBook(event.id, quantity)
      setSuccess('Booking confirmed!')
      setQuantity(1)
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  return (
    <article className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">

      <div className="bg-gradient-to-br from-indigo-700 to-slate-950 p-6 text-white">
        <span className="rounded-full bg-white/20 px-3 py-1 text-xs">
          {event.category}
        </span>

        <h2 className="mt-5 text-2xl font-bold">
          {event.name}
        </h2>

        <p className="mt-2 text-sm text-indigo-200">
          {event.eventCode}
        </p>
      </div>

      <div className="space-y-4 p-5">

        <div>
          <p className="text-xs font-semibold uppercase text-slate-400">
            Venue
          </p>
          <p className="font-medium">{event.venue}</p>
        </div>

        <div>
          <p className="text-xs font-semibold uppercase text-slate-400">
            Date and time
          </p>
          <p>
            {new Date(event.eventDateTime).toLocaleString('en-IN')}
          </p>
        </div>

        <div className="flex items-center justify-between">
          <span className="text-2xl font-bold text-indigo-600">
            ₹{Number(event.ticketPrice).toLocaleString('en-IN')}
          </span>

          <span className="rounded-full bg-slate-100 px-3 py-1 text-sm">
            {event.seatsAvailable} seats left
          </span>
        </div>

        {error && (
          <p role="alert" className="rounded-lg bg-red-50 p-3 text-sm text-red-700">
            {error}
          </p>
        )}

        {success && (
          <p role="status" className="rounded-lg bg-green-50 p-3 text-sm text-green-700">
            {success}
          </p>
        )}

        <form onSubmit={handleBooking} className="space-y-3">

          <label
            htmlFor={`quantity-${event.id}`}
            className="block text-sm font-medium"
          >
            Number of tickets
          </label>

          <input
            id={`quantity-${event.id}`}
            type="number"
            min="1"
            max={event.seatsAvailable}
            step="1"
            value={quantity}
            disabled={!bookable || loading}
            onChange={(e) => setQuantity(Number(e.target.value))}
            className="w-full rounded-lg border border-slate-300 px-3 py-2"
            required
          />

          <p className="text-sm text-slate-600">
            Total: ₹{(
              quantity * Number(event.ticketPrice)
            ).toLocaleString('en-IN')}
          </p>

          <button
            type="submit"
            disabled={!bookable || loading}
            className="w-full rounded-lg bg-indigo-600 py-3 font-semibold text-white hover:bg-indigo-700 disabled:bg-slate-400"
          >
            {loading
              ? 'Booking...'
              : !bookable
                ? event.seatsAvailable === 0
                  ? 'Sold Out'
                  : 'Booking Closed'
                : 'Book Tickets'}
          </button>

        </form>
      </div>
    </article>
  )
}