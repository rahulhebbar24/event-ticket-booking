import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import AuthPage from '../pages/AuthPage'
import { apiRequest } from '../api/client'

vi.mock('../api/client', () => ({
  apiRequest: vi.fn(),
}))

describe('Authentication page', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    sessionStorage.clear()
  })

  function renderLogin(onLogin = vi.fn()) {
    render(
      <MemoryRouter>
        <AuthPage mode="login" onLogin={onLogin} />
      </MemoryRouter>,
    )
  }

  it('displays the login form', () => {
    renderLogin()

    expect(screen.getByLabelText('Email')).toBeInTheDocument()
    expect(screen.getByLabelText('Password')).toBeInTheDocument()
    expect(
      screen.getByRole('button', { name: 'Login' }),
    ).toBeInTheDocument()
  })

  it('logs in with valid credentials', async () => {
    const user = userEvent.setup()
    const onLogin = vi.fn()

    const session = {
      email: 'user@example.com',
      role: 'USER',
      token: 'test-token',
    }

    apiRequest.mockResolvedValue(session)

    renderLogin(onLogin)

    await user.type(
      screen.getByLabelText('Email'),
      'user@example.com',
    )

    await user.type(
      screen.getByLabelText('Password'),
      'Password123',
    )

    await user.click(
      screen.getByRole('button', { name: 'Login' }),
    )

    expect(apiRequest).toHaveBeenCalledWith('/auth/login', {
      method: 'POST',
      body: JSON.stringify({
        email: 'user@example.com',
        password: 'Password123',
      }),
    })

    expect(onLogin).toHaveBeenCalledWith(session)
  })

  it('displays invalid credentials error', async () => {
    const user = userEvent.setup()

    apiRequest.mockRejectedValue(
      new Error('Invalid email or password'),
    )

    renderLogin()

    await user.type(
      screen.getByLabelText('Email'),
      'user@example.com',
    )

    await user.type(
      screen.getByLabelText('Password'),
      'wrongpassword',
    )

    await user.click(
      screen.getByRole('button', { name: 'Login' }),
    )

    expect(
      await screen.findByRole('alert'),
    ).toHaveTextContent('Invalid email or password')
  })

  it('registers a new user', async () => {
    const user = userEvent.setup()

    apiRequest.mockResolvedValue({
      email: 'user@example.com',
    })

    render(
      <MemoryRouter>
        <AuthPage mode="register" onLogin={vi.fn()} />
      </MemoryRouter>,
    )

    await user.type(screen.getByLabelText('Name'), 'Rahul')

    await user.type(
      screen.getByLabelText('Email'),
      'user@example.com',
    )

    await user.type(
      screen.getByLabelText('Password'),
      'Password123',
    )

    await user.click(
      screen.getByRole('button', { name: 'Register' }),
    )

    expect(apiRequest).toHaveBeenCalledWith('/auth/register', {
      method: 'POST',
      body: JSON.stringify({
        name: 'Rahul',
        email: 'user@example.com',
        password: 'Password123',
      }),
    })
  })
})