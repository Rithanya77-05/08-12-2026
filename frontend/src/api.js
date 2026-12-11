import axios from 'axios'

// '/api' works both with the Vite dev proxy and behind nginx in Docker.
// Set VITE_API_URL only if the backend runs somewhere else.
const api = axios.create({ baseURL: import.meta.env.VITE_API_URL || '/api' })

api.interceptors.request.use(config => {
  const token = localStorage.getItem('bookshelf_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

export default api
