import { describe, it, expect } from 'vitest'
import { isValidSeatCount, buildEventPayload } from '../api/adminUtils'

describe('Admin event management', () => {
  it('accepts positive whole seat counts', () => {
    expect(isValidSeatCount(50)).toBe(true)
  })

  it('rejects zero seats for seat addition', () => {
    expect(isValidSeatCount(0)).toBe(false)
  })

  it('rejects negative seat counts', () => {
    expect(isValidSeatCount(-5)).toBe(false)
  })

  it('rejects fractional seat counts', () => {
    expect(isValidSeatCount(2.5)).toBe(false)
  })

  it('rejects empty seat counts', () => {
    expect(isValidSeatCount('')).toBe(false)
  })

  it('converts event form values into an API payload', () => {
    const form = {
      eventCode: 'EVT001',
      name: 'Music Festival',
      venue: 'Palace Grounds',
      category: 'Music',
      eventDateTime: '2027-02-10T18:00',
      ticketPrice: '500',
      seatsAvailable: '100',
    }

    expect(buildEventPayload(form)).toEqual({
      eventCode: 'EVT001',
      name: 'Music Festival',
      venue: 'Palace Grounds',
      category: 'Music',
      eventDateTime: '2027-02-10T18:00',
      ticketPrice: 500,
      seatsAvailable: 100,
    })
  })
})