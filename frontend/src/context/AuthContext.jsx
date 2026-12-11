import { createContext, useContext, useEffect, useState } from 'react'
import api from '../api/client'

const AuthContext = createContext(null)
export const useAuth = () => useContext(AuthContext)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    if (!localStorage.getItem('token')) return setLoading(false)
    api.get('/auth/me').then((r) => setUser(r.data)).catch(() => {}).finally(() => setLoading(false))
  }, [])

  const authenticate = async (path, body) => {
    const { data } = await api.post(`/auth/${path}`, body)
    localStorage.setItem('token', data.token)
    setUser(data.user)
  }
  const login = (b) => authenticate('login', b)
  const register = (b) => authenticate('register', b)
  const logout = () => { localStorage.removeItem('token'); setUser(null) }

  return <AuthContext.Provider value={{ user, loading, login, register, logout }}>{children}</AuthContext.Provider>
}
