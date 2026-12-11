import { describe, it, expect, beforeEach, vi } from 'vitest'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import App from './App'
import api from './api'

vi.mock('./api', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
    put: vi.fn(),
    delete: vi.fn()
  }
}))

const books = [
  {
    id: 1,
    title: 'Clean Code',
    author: 'Robert Martin',
    genre: 'Technology',
    description: 'Agile software craftsmanship.',
    totalCopies: 3,
    availableCopies: 2
  },
  {
    id: 2,
    title: 'The Alchemist',
    author: 'Paulo Coelho',
    genre: 'Fiction',
    description: 'A shepherd searches for his legend.',
    totalCopies: 2,
    availableCopies: 0
  }
]

const loans = [
  {
    id: 7,
    bookId: 1,
    bookTitle: 'Clean Code',
    bookAuthor: 'Robert Martin',
    memberId: 5,
    memberName: 'Test Member',
    borrowedOn: '2026-12-01',
    dueOn: '2026-12-15',
    returnedOn: null,
    status: 'ACTIVE'
  }
]

function signIn(role, name) {
  localStorage.setItem('bookshelf_token', 'test-token')
  localStorage.setItem('bookshelf_user', JSON.stringify({ id: 5, name, role }))
}

function mockApi(loanList = loans) {
  api.get.mockImplementation(url =>
    Promise.resolve({ data: url === '/books' ? books : url === '/loans' ? loanList : [] })
  )
}

describe('BookShelf App', () => {
  beforeEach(() => {
    localStorage.clear()
    vi.clearAllMocks()
  })

  it('displays the login screen', () => {
    render(<App />)

    expect(screen.getByRole('heading', { name: 'Welcome back' })).toBeInTheDocument()
    expect(screen.getByLabelText('Email')).toBeInTheDocument()
    expect(screen.getByLabelText('Password')).toBeInTheDocument()
  })

  it('opens the registration screen', async () => {
    const user = userEvent.setup()
    render(<App />)

    await user.click(screen.getByRole('button', { name: 'Create an account' }))

    expect(screen.getByRole('heading', { name: 'Create your account' })).toBeInTheDocument()
    expect(screen.getByLabelText('Full name')).toBeInTheDocument()
  })

  it('switches back to the login screen', async () => {
    const user = userEvent.setup()
    render(<App />)

    await user.click(screen.getByRole('button', { name: 'Create an account' }))
    await user.click(screen.getByRole('button', { name: 'I already have an account' }))

    expect(screen.getByRole('heading', { name: 'Welcome back' })).toBeInTheDocument()
  })

  it('stores the token after a successful login', async () => {
    api.post.mockResolvedValue({
      data: {
        token: 'jwt-token',
        tokenType: 'Bearer',
        user: { id: 5, name: 'Test Member', email: 'm@test.com', role: 'MEMBER' }
      }
    })
    mockApi()

    const user = userEvent.setup()
    render(<App />)

    await user.type(screen.getByLabelText('Email'), 'm@test.com')
    await user.type(screen.getByLabelText('Password'), 'password123')
    await user.click(screen.getByRole('button', { name: 'Log in' }))

    expect(await screen.findByText('Clean Code')).toBeInTheDocument()
    expect(localStorage.getItem('bookshelf_token')).toBe('jwt-token')
    expect(api.post).toHaveBeenCalledWith('/auth/login', { email: 'm@test.com', password: 'password123' })
  })

  it('shows the error message when login fails', async () => {
    api.post.mockRejectedValue({ response: { data: { message: 'Invalid email or password' } } })

    const user = userEvent.setup()
    render(<App />)

    await user.type(screen.getByLabelText('Email'), 'm@test.com')
    await user.type(screen.getByLabelText('Password'), 'wrong')
    await user.click(screen.getByRole('button', { name: 'Log in' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid email or password')
  })

  it('loads books on the dashboard', async () => {
    signIn('MEMBER', 'Test Member')
    mockApi()

    render(<App />)

    expect(await screen.findByText('Clean Code')).toBeInTheDocument()
    expect(screen.getByText('The Alchemist')).toBeInTheDocument()
    expect(screen.getByText('Test Member')).toBeInTheDocument()
    expect(screen.getByText('2 of 3 available')).toBeInTheDocument()
    expect(api.get).toHaveBeenCalledWith('/books')
    expect(api.get).toHaveBeenCalledWith('/loans')
  })

  it('searches books by title', async () => {
    signIn('MEMBER', 'Test Member')
    mockApi()

    const user = userEvent.setup()
    render(<App />)

    expect(await screen.findByText('Clean Code')).toBeInTheDocument()
    expect(screen.getByText('The Alchemist')).toBeInTheDocument()

    await user.type(screen.getByPlaceholderText('Search by title or author…'), 'alchemist')

    expect(screen.getByText('The Alchemist')).toBeInTheDocument()
    expect(screen.queryByText('Clean Code')).not.toBeInTheDocument()
  })

  it('disables borrowing when no copies are available', async () => {
    signIn('MEMBER', 'Test Member')
    mockApi()

    render(<App />)

    await screen.findByText('The Alchemist')

    expect(screen.getByRole('button', { name: 'Unavailable' })).toBeDisabled()
  })

  it('shows "Borrowed" for a book the member already has', async () => {
    signIn('MEMBER', 'Test Member')
    mockApi() // sample loan belongs to this member and is still active

    render(<App />)

    await screen.findByText('Clean Code')

    expect(screen.getByRole('button', { name: 'Borrowed' })).toBeDisabled()
  })

  it('borrows a book', async () => {
    signIn('MEMBER', 'Test Member')
    mockApi([]) // member has no loans yet
    api.post.mockResolvedValue({ data: { dueOn: '2026-12-25' } })

    const user = userEvent.setup()
    render(<App />)

    await screen.findByText('Clean Code')
    await user.click(screen.getAllByRole('button', { name: 'Borrow' })[0])

    await waitFor(() => expect(api.post).toHaveBeenCalledWith('/loans/borrow/1'))
    expect(await screen.findByText(/You borrowed/)).toBeInTheDocument()
  })

  it('shows the add-book button to admins only', async () => {
    signIn('ADMIN', 'Test Admin')
    mockApi()

    const { unmount } = render(<App />)

    await screen.findByText('Clean Code')
    expect(screen.getByRole('button', { name: /Add book/ })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Edit Clean Code' })).toBeInTheDocument()

    unmount()
    localStorage.clear()
    signIn('MEMBER', 'Test Member')

    render(<App />)

    await screen.findByText('Clean Code')
    expect(screen.queryByRole('button', { name: /Add book/ })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Edit Clean Code' })).not.toBeInTheDocument()
  })

  it('lists loans and returns a book', async () => {
    signIn('MEMBER', 'Test Member')
    mockApi()
    api.put.mockResolvedValue({ data: {} })

    const user = userEvent.setup()
    render(<App />)

    await screen.findByText('Clean Code')
    await user.click(screen.getByRole('button', { name: 'My loans' }))

    expect(screen.getByText('Active')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Return Clean Code' }))

    await waitFor(() => expect(api.put).toHaveBeenCalledWith('/loans/7/return'))
  })

  it('logs out and returns to the login screen', async () => {
    signIn('MEMBER', 'Test Member')
    mockApi()

    const user = userEvent.setup()
    render(<App />)

    await screen.findByText('Clean Code')
    await user.click(screen.getByRole('button', { name: /Log out/ }))

    expect(screen.getByRole('heading', { name: 'Welcome back' })).toBeInTheDocument()
    expect(localStorage.getItem('bookshelf_token')).toBeNull()
  })
})
