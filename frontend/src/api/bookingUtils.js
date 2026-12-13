export function canCancelBooking(booking, eventDateTime) {
  if (booking?.status !== "CONFIRMED" || !eventDateTime) {
    return false;
  }

  const eventTime = new Date(eventDateTime).getTime();

  return Number.isFinite(eventTime) && eventTime > Date.now();
}

