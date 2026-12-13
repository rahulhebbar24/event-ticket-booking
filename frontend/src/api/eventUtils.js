export function buildSearchPath(filters) {
  const params = new URLSearchParams()

  Object.entries(filters).forEach(([key, value]) => {
    if (
      value !== null &&
      value !== undefined &&
      String(value).trim() !== ''
    ) {
      params.set(key, String(value).trim())
    }
  })

  const query = params.toString()

  return query ? `/events/search?${query}` : '/events'
}

export function canBookEvent(event) {
  return (
    event.seatsAvailable > 0 &&
    new Date(event.eventDateTime).getTime() > Date.now()
  )
}

export function isValidQuantity(quantity, availableSeats) {
  return (
    Number.isInteger(quantity) &&
    quantity >= 1 &&
    quantity <= availableSeats
  )
}