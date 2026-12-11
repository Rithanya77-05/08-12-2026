import React, { useEffect, useMemo, useState } from 'react'
import { BookOpen, Library, LogOut, Pencil, Plus, RotateCcw, Search, Trash2, X } from 'lucide-react'
import api from './api'

const emptyBook = { title: '', author: '', isbn: '', genre: '', description: '', totalCopies: 1 }

const formatDate = value =>
  value
    ? new Date(`${value}T00:00:00`).toLocaleDateString([], { day: 'numeric', month: 'short', year: 'numeric' })
    : '—'

const statusLabel = { ACTIVE: 'Active', OVERDUE: 'Overdue', RETURNED: 'Returned' }

function errorText(err) {
  const data = err?.response?.data
  if (data?.fieldErrors) return Object.values(data.fieldErrors).join(' · ')
  return data?.message || data?.error || 'Something went wrong. Please try again.'
}

export default function App() {
  const [token, setToken] = useState(() => localStorage.getItem('bookshelf_token'))
  const [user, setUser] = useState(() => {
    try {
      return JSON.parse(localStorage.getItem('bookshelf_user'))
    } catch {
      return null
    }
  })

  const handleAuth = data => {
    localStorage.setItem('bookshelf_token', data.token)
    localStorage.setItem('bookshelf_user', JSON.stringify(data.user))
    setToken(data.token)
    setUser(data.user)
  }

  const handleLogout = () => {
    localStorage.removeItem('bookshelf_token')
    localStorage.removeItem('bookshelf_user')
    setToken(null)
    setUser(null)
  }

  if (!token || !user) return <AuthScreen onAuth={handleAuth} />
  return <Dashboard user={user} onLogout={handleLogout} />
}

/* ---------------------------------------------------------------- Auth */

function AuthScreen({ onAuth }) {
  const [mode, setMode] = useState('login')
  const [form, setForm] = useState({ name: '', email: '', password: '' })
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const isLogin = mode === 'login'
  const set = field => e => setForm({ ...form, [field]: e.target.value })

  const submit = async e => {
    e.preventDefault()
    setError('')
    setBusy(true)
    try {
      const payload = isLogin ? { email: form.email, password: form.password } : form
      const { data } = await api.post(isLogin ? '/auth/login' : '/auth/register', payload)
      onAuth(data)
    } catch (err) {
      setError(errorText(err))
    } finally {
      setBusy(false)
    }
  }

  return (
    <main className="auth-page">
      <section className="auth-card">
        <div className="brand">
          <Library size={28} />
          <span>BookShelf</span>
        </div>

        <h2>{isLogin ? 'Welcome back' : 'Create your account'}</h2>
        <p className="muted">
          {isLogin ? 'Log in to browse and borrow books.' : 'Join the library to start borrowing.'}
        </p>

        <form onSubmit={submit}>
          {!isLogin && (
            <label>
              Full name
              <input value={form.name} onChange={set('name')} required maxLength={80} autoComplete="name" />
            </label>
          )}

          <label>
            Email
            <input type="email" value={form.email} onChange={set('email')} required autoComplete="email" />
          </label>

          <label>
            Password
            <input
              type="password"
              value={form.password}
              onChange={set('password')}
              required
              minLength={isLogin ? 1 : 8}
              autoComplete={isLogin ? 'current-password' : 'new-password'}
            />
          </label>

          {!isLogin && <p className="hint">Use at least 8 characters.</p>}
          {error && <div className="notice error" role="alert">{error}</div>}

          <button className="primary" type="submit" disabled={busy}>
            {busy ? 'Please wait…' : isLogin ? 'Log in' : 'Sign up'}
          </button>
        </form>

        <button
          type="button"
          className="link"
          onClick={() => {
            setMode(isLogin ? 'register' : 'login')
            setError('')
          }}
        >
          {isLogin ? 'Create an account' : 'I already have an account'}
        </button>
      </section>
    </main>
  )
}

/* ----------------------------------------------------------- Dashboard */

function Dashboard({ user, onLogout }) {
  const isAdmin = user.role === 'ADMIN'

  const [books, setBooks] = useState([])
  const [loans, setLoans] = useState([])
  const [loading, setLoading] = useState(true)
  const [tab, setTab] = useState('books')
  const [query, setQuery] = useState('')
  const [genre, setGenre] = useState('ALL')
  const [notice, setNotice] = useState(null)
  const [editing, setEditing] = useState(null) // null | 'new' | a book

  const load = async () => {
    try {
      const [b, l] = await Promise.all([api.get('/books'), api.get('/loans')])
      setBooks(b.data)
      setLoans(l.data)
    } catch (err) {
      if (err?.response?.status === 401) {
        onLogout()
        return
      }
      setNotice({ type: 'error', text: errorText(err) })
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    load()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const genres = useMemo(
    () => [...new Set(books.map(b => b.genre).filter(Boolean))].sort(),
    [books]
  )

  const visibleBooks = useMemo(() => {
    const q = query.trim().toLowerCase()
    return books.filter(b => {
      const matchesText = !q || b.title.toLowerCase().includes(q) || b.author.toLowerCase().includes(q)
      const matchesGenre = genre === 'ALL' || b.genre === genre
      return matchesText && matchesGenre
    })
  }, [books, query, genre])

  const myOpenBookIds = useMemo(
    () => new Set(loans.filter(l => l.status !== 'RETURNED' && l.memberId === user.id).map(l => l.bookId)),
    [loans, user.id]
  )

  const stats = {
    titles: books.length,
    available: books.reduce((sum, b) => sum + b.availableCopies, 0),
    onLoan: loans.filter(l => l.status !== 'RETURNED').length,
    overdue: loans.filter(l => l.status === 'OVERDUE').length
  }

  const run = async (action, successText) => {
    try {
      const result = await action()
      setNotice({ type: 'ok', text: typeof successText === 'function' ? successText(result) : successText })
      await load()
    } catch (err) {
      setNotice({ type: 'error', text: errorText(err) })
    }
  }

  const borrow = book =>
    run(
      () => api.post(`/loans/borrow/${book.id}`),
      res => `You borrowed “${book.title}”. Due ${formatDate(res?.data?.dueOn)}.`
    )

  const giveBack = loan => run(() => api.put(`/loans/${loan.id}/return`), `“${loan.bookTitle}” returned. Thank you!`)

  const removeBook = book => {
    if (!window.confirm(`Delete “${book.title}”?`)) return
    run(() => api.delete(`/books/${book.id}`), `“${book.title}” deleted.`)
  }

  const saveBook = async form => {
    const payload = { ...form, totalCopies: Number(form.totalCopies) }
    const isNew = editing === 'new'
    try {
      if (isNew) await api.post('/books', payload)
      else await api.put(`/books/${editing.id}`, payload)
      setEditing(null)
      setNotice({ type: 'ok', text: isNew ? 'Book added.' : 'Book updated.' })
      await load()
    } catch (err) {
      return errorText(err) // shown inside the form
    }
  }

  return (
    <div className="app">
      <header className="topbar">
        <div className="brand">
          <Library size={24} />
          <span>BookShelf</span>
        </div>

        <nav className="tabs">
          <button className={tab === 'books' ? 'tab active' : 'tab'} onClick={() => setTab('books')}>
            Books
          </button>
          <button className={tab === 'loans' ? 'tab active' : 'tab'} onClick={() => setTab('loans')}>
            {isAdmin ? 'All loans' : 'My loans'}
          </button>
        </nav>

        <div className="user">
          <span className="user-name">{user.name}</span>
          <span className={isAdmin ? 'badge admin' : 'badge'}>{isAdmin ? 'Admin' : 'Member'}</span>
          <button className="ghost" onClick={onLogout}>
            <LogOut size={16} /> Log out
          </button>
        </div>
      </header>

      <main className="content">
        <section className="stats">
          <Stat label="Titles" value={stats.titles} />
          <Stat label="Copies available" value={stats.available} />
          <Stat label="Books on loan" value={stats.onLoan} />
          <Stat label="Overdue" value={stats.overdue} warn={stats.overdue > 0} />
        </section>

        {notice && (
          <div className={`notice ${notice.type}`} role="status">
            <span>{notice.text}</span>
            <button className="icon" aria-label="Dismiss message" onClick={() => setNotice(null)}>
              <X size={16} />
            </button>
          </div>
        )}

        {loading ? (
          <p className="muted">Loading…</p>
        ) : tab === 'books' ? (
          <>
            <div className="toolbar">
              <div className="search">
                <Search size={16} />
                <input
                  placeholder="Search by title or author…"
                  value={query}
                  onChange={e => setQuery(e.target.value)}
                />
              </div>

              <select value={genre} onChange={e => setGenre(e.target.value)} aria-label="Filter by genre">
                <option value="ALL">All genres</option>
                {genres.map(g => (
                  <option key={g} value={g}>{g}</option>
                ))}
              </select>

              {isAdmin && (
                <button className="primary" onClick={() => setEditing('new')}>
                  <Plus size={16} /> Add book
                </button>
              )}
            </div>

            {visibleBooks.length === 0 ? (
              <p className="empty">No books match your search.</p>
            ) : (
              <div className="grid">
                {visibleBooks.map(book => (
                  <BookCard
                    key={book.id}
                    book={book}
                    isAdmin={isAdmin}
                    alreadyBorrowed={myOpenBookIds.has(book.id)}
                    onBorrow={() => borrow(book)}
                    onEdit={() => setEditing(book)}
                    onDelete={() => removeBook(book)}
                  />
                ))}
              </div>
            )}
          </>
        ) : (
          <LoanTable loans={loans} isAdmin={isAdmin} onReturn={giveBack} />
        )}
      </main>

      {editing && (
        <BookForm
          initial={editing === 'new' ? emptyBook : toForm(editing)}
          title={editing === 'new' ? 'Add a book' : 'Edit book'}
          onClose={() => setEditing(null)}
          onSave={saveBook}
        />
      )}
    </div>
  )
}

const toForm = book => ({
  title: book.title || '',
  author: book.author || '',
  isbn: book.isbn || '',
  genre: book.genre || '',
  description: book.description || '',
  totalCopies: book.totalCopies
})

function Stat({ label, value, warn }) {
  return (
    <div className={warn ? 'stat warn' : 'stat'}>
      <strong>{value}</strong>
      <span>{label}</span>
    </div>
  )
}

function BookCard({ book, isAdmin, alreadyBorrowed, onBorrow, onEdit, onDelete }) {
  const soldOut = book.availableCopies <= 0

  return (
    <article className="book">
      <div className="cover" aria-hidden="true">
        <BookOpen size={26} />
      </div>

      <div className="book-body">
        <h3>{book.title}</h3>
        <p className="author">{book.author}</p>
        {book.genre && <span className="chip">{book.genre}</span>}
        {book.description && <p className="desc">{book.description}</p>}
        <p className={soldOut ? 'stock none' : 'stock'}>
          {book.availableCopies} of {book.totalCopies} available
        </p>
      </div>

      <div className="book-actions">
        <button className="primary" disabled={soldOut || alreadyBorrowed} onClick={onBorrow}>
          {alreadyBorrowed ? 'Borrowed' : soldOut ? 'Unavailable' : 'Borrow'}
        </button>

        {isAdmin && (
          <>
            <button className="icon" aria-label={`Edit ${book.title}`} onClick={onEdit}>
              <Pencil size={16} />
            </button>
            <button className="icon danger" aria-label={`Delete ${book.title}`} onClick={onDelete}>
              <Trash2 size={16} />
            </button>
          </>
        )}
      </div>
    </article>
  )
}

function LoanTable({ loans, isAdmin, onReturn }) {
  if (loans.length === 0) return <p className="empty">No loans yet. Borrow a book from the Books tab.</p>

  return (
    <div className="table-wrap">
      <table>
        <thead>
          <tr>
            <th>Book</th>
            {isAdmin && <th>Member</th>}
            <th>Borrowed</th>
            <th>Due</th>
            <th>Status</th>
            <th />
          </tr>
        </thead>
        <tbody>
          {loans.map(loan => (
            <tr key={loan.id}>
              <td>
                <strong>{loan.bookTitle}</strong>
                <div className="muted small">{loan.bookAuthor}</div>
              </td>
              {isAdmin && <td>{loan.memberName}</td>}
              <td>{formatDate(loan.borrowedOn)}</td>
              <td>{loan.returnedOn ? `Returned ${formatDate(loan.returnedOn)}` : formatDate(loan.dueOn)}</td>
              <td>
                <span className={`status ${loan.status.toLowerCase()}`}>{statusLabel[loan.status] || loan.status}</span>
              </td>
              <td>
                {loan.status !== 'RETURNED' && (
                  <button className="ghost" aria-label={`Return ${loan.bookTitle}`} onClick={() => onReturn(loan)}>
                    <RotateCcw size={14} /> Return
                  </button>
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}

function BookForm({ initial, title, onClose, onSave }) {
  const [form, setForm] = useState(initial)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const set = field => e => setForm({ ...form, [field]: e.target.value })

  const submit = async e => {
    e.preventDefault()
    setBusy(true)
    setError('')
    const message = await onSave(form)
    if (message) setError(message)
    setBusy(false)
  }

  return (
    <div className="overlay" role="dialog" aria-modal="true" aria-label={title}>
      <form className="modal" onSubmit={submit}>
        <div className="modal-head">
          <h2>{title}</h2>
          <button type="button" className="icon" aria-label="Close" onClick={onClose}>
            <X size={18} />
          </button>
        </div>

        <label>
          Title
          <input value={form.title} onChange={set('title')} required maxLength={200} />
        </label>

        <label>
          Author
          <input value={form.author} onChange={set('author')} required maxLength={140} />
        </label>

        <div className="row">
          <label>
            ISBN
            <input value={form.isbn} onChange={set('isbn')} maxLength={40} />
          </label>
          <label>
            Genre
            <input value={form.genre} onChange={set('genre')} maxLength={60} />
          </label>
          <label>
            Copies
            <input
              type="number"
              min="1"
              max="1000"
              value={form.totalCopies}
              onChange={set('totalCopies')}
              required
            />
          </label>
        </div>

        <label>
          Description
          <textarea rows={3} value={form.description} onChange={set('description')} maxLength={2000} />
        </label>

        {error && <div className="notice error" role="alert">{error}</div>}

        <div className="modal-actions">
          <button type="button" className="ghost" onClick={onClose}>Cancel</button>
          <button type="submit" className="primary" disabled={busy}>
            {busy ? 'Saving…' : 'Save book'}
          </button>
        </div>
      </form>
    </div>
  )
}
