import { useEffect, useState } from 'react'
import { apiRequest } from '../api/client'
import { canCancelBooking } from '../api/bookingUtils'

export default function MyBookingsPage() {
  const [bookings, setBookings] = useState([])
  const [eventDates, setEventDates] = useState({})
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [cancelling, setCancelling] = useState(null)

  useEffect(() => {
    let active = true

    async function loadBookings() {
      try {
        const data = await apiRequest('/bookings/me')

        const eventIds = [
          ...new Set(data.map((booking) => booking.eventId)),
        ]

        const dates = await Promise.all(
          eventIds.map(async (id) => {
            try {
              const event = await apiRequest(`/events/${id}`)
              return [id, event.eventDateTime]
            } catch {
              return [id, null]
            }
          }),
        )

        if (active) {
          setBookings(data)
          setEventDates(Object.fromEntries(dates))
        }
      } catch (err) {
        if (active) setError(err.message)
      } finally {
        if (active) setLoading(false)
      }
    }

    loadBookings()

    return () => {
      active = false
    }
  }, [])

  async function cancelBooking(booking) {
    if (!canCancelBooking(
      booking,
      eventDates[booking.eventId],
    )) return

    if (!window.confirm(
      'Are you sure you want to cancel this booking?',
    )) return

    setError('')
    setSuccess('')
    setCancelling(booking.id)

    try {
      await apiRequest(
        `/bookings/${booking.id}/cancel`,
        { method: 'POST' },
      )

      setBookings((previous) =>
        previous.map((item) =>
          item.id === booking.id
            ? { ...item, status: 'CANCELLED' }
            : item,
        ),
      )

      setSuccess('Booking cancelled successfully!')
    } catch (err) {
      setError(err.message)
    } finally {
      setCancelling(null)
    }
  }

  return (
    <main className="mx-auto max-w-7xl px-5 py-10">
      <h1 className="text-3xl font-bold text-slate-900">
        My Bookings
      </h1>

      <p className="text-slate-500 mt-2 mb-8">
        View and manage your event tickets.
      </p>

      {error && (
        <div role="alert"
          className="bg-red-50 text-red-700 p-4 rounded-lg mb-4">
          {error}
        </div>
      )}

      {success && (
        <div role="status"
          className="bg-green-50 text-green-700 p-4 rounded-lg mb-4">
          {success}
        </div>
      )}

      {loading ? (
        <p>Loading bookings...</p>
      ) : error && bookings.length === 0 ? (
        <p>Unable to load bookings.</p>
      ) : bookings.length === 0 ? (
        <div className="bg-white border border-slate-200 rounded-xl p-10 text-center">
          <h2 className="font-semibold text-xl">
            No bookings yet
          </h2>

          <p className="text-slate-500 mt-2">
            Explore events and book your first ticket.
          </p>
        </div>
      ) : (
        <div className="grid gap-5 md:grid-cols-2 lg:grid-cols-3">
          {bookings.map((booking) => (
            <article
              key={booking.id}
              className="bg-white border border-slate-200 rounded-xl p-6 shadow-sm"
            >
              <div className="flex justify-between items-start gap-2">
                <h2 className="text-xl font-bold">
                  {booking.eventName}
                </h2>

                <span className={`text-xs font-semibold px-3 py-1 rounded-full ${
                  booking.status === 'CONFIRMED'
                    ? 'bg-green-100 text-green-700'
                    : 'bg-red-100 text-red-700'
                }`}>
                  {booking.status}
                </span>
              </div>

              <div className="mt-5 space-y-3 text-sm text-slate-600">
                <p>Booking ID: #{booking.id}</p>

                <p>Tickets: {booking.quantity}</p>

                <p>
                  Booked on:{' '}
                  {new Date(
                    booking.bookingDateTime,
                  ).toLocaleString('en-IN')}
                </p>

                <p>
                  Event date:{' '}
                  {eventDates[booking.eventId]
                    ? new Date(
                        eventDates[booking.eventId],
                      ).toLocaleString('en-IN')
                    : 'Unavailable'}
                </p>

                <p className="text-xl font-bold text-indigo-600">
                  ₹{Number(booking.totalPrice).toFixed(2)}
                </p>
              </div>

              {canCancelBooking(
                booking,
                eventDates[booking.eventId],
              ) && (
                <button
                  type="button"
                  disabled={cancelling !== null}
                  onClick={() => cancelBooking(booking)}
                  className="mt-6 w-full bg-red-600 hover:bg-red-700 text-white py-3 rounded-lg disabled:opacity-50"
                >
                  {cancelling === booking.id
                    ? 'Cancelling...'
                    : 'Cancel Booking'}
                </button>
              )}
            </article>
          ))}
        </div>
      )}
    </main>
  )
}