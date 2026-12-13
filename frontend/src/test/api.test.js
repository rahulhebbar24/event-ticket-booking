import { describe, it, expect, vi, beforeEach } from 'vitest'
import { apiRequest } from '../api/client'

describe('API client', () => {
  beforeEach(() => {
    sessionStorage.clear()
    vi.stubGlobal('fetch', vi.fn())
  })

  it('returns successful JSON responses', async () => {
    fetch.mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => ({ email: 'user@example.com' }),
    })

    const result = await apiRequest('/auth/login')

    expect(result.email).toBe('user@example.com')
  })

  it('includes JWT in authenticated requests', async () => {
    sessionStorage.setItem('token', 'test-token')

    fetch.mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => [],
    })

    await apiRequest('/events')

    expect(fetch).toHaveBeenCalledWith(
      '/api/events',
      expect.objectContaining({
        headers: expect.objectContaining({
          Authorization: 'Bearer test-token',
        }),
      }),
    )
  })

  it('throws the backend error message', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 401,
      json: async () => ({
        message: 'Invalid email or password',
      }),
    })

    await expect(
      apiRequest('/auth/login'),
    ).rejects.toThrow('Invalid email or password')
  })

  it('handles empty successful responses', async () => {
    fetch.mockResolvedValue({
      ok: true,
      status: 204,
    })

    expect(await apiRequest('/events/1')).toBeNull()
  })
})