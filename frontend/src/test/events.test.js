import { describe, it, expect } from 'vitest'
import {
  buildSearchPath,
  canBookEvent,
  isValidQuantity,
} from '../api/eventUtils'

describe('Event search', () => {
  it('returns upcoming events path without filters', () => {
    expect(buildSearchPath({ name: '', venue: '' }))
      .toBe('/events')
  })

  it('includes non-empty search filters', () => {
    expect(buildSearchPath({
      name: 'Music Festival',
      venue: '',
      category: 'Music',
    })).toBe('/events/search?name=Music+Festival&category=Music')
  })

  it('supports zero minimum price', () => {
    expect(buildSearchPath({ minPrice: '0' }))
      .toBe('/events/search?minPrice=0')
  })
})

describe('Ticket booking validation', () => {
  const futureEvent = {
    eventDateTime: '2099-01-01T10:00:00',
    seatsAvailable: 10,
  }

  it('allows booking upcoming events with available seats', () => {
    expect(canBookEvent(futureEvent)).toBe(true)
  })

  it('prevents booking sold-out events', () => {
    expect(canBookEvent({
      ...futureEvent,
      seatsAvailable: 0,
    })).toBe(false)
  })

  it('prevents booking past events', () => {
    expect(canBookEvent({
      ...futureEvent,
      eventDateTime: '2000-01-01T10:00:00',
    })).toBe(false)
  })

  it('accepts valid ticket quantities', () => {
    expect(isValidQuantity(2, 10)).toBe(true)
  })

  it('rejects invalid ticket quantities', () => {
    for (const quantity of [0, -1, 2.5, 11, NaN]) {
      expect(isValidQuantity(quantity, 10)).toBe(false)
    }
  })
})