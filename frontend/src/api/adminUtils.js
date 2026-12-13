export function isValidSeatCount(value) {
  const count = Number(value)

  return Number.isInteger(count)
    && count > 0
    && count <= 2147483647
}

export function buildEventPayload(form) {
  return {
    eventCode: form.eventCode.trim(),
    name: form.name.trim(),
    venue: form.venue.trim(),
    category: form.category.trim(),
    eventDateTime: form.eventDateTime,
    ticketPrice: Number(form.ticketPrice),
    seatsAvailable: Number(form.seatsAvailable),
  }
}