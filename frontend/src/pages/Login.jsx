import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

export default function Login() {
  const { login, register } = useAuth()
  const nav = useNavigate()
  const [mode, setMode] = useState('login')
  const [form, setForm] = useState({ name: '', email: '', password: '' })
  const [error, setError] = useState('')

  const submit = async (e) => {
    e.preventDefault(); setError('')
    try { await (mode === 'login' ? login(form) : register(form)); nav('/') }
    catch (err) { setError(err.response?.data?.message || 'Something went wrong') }
  }
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })
  const input = 'w-full rounded-md border border-slate-300 px-3 py-2 text-sm'

  return (
    <div className="min-h-screen flex items-center justify-center">
      <form onSubmit={submit} className="w-80 space-y-3 rounded-xl border bg-white p-6 shadow-sm">
        <h1 className="text-lg font-semibold">TaskFlow</h1>
        {mode === 'register' && <input className={input} placeholder="Name" value={form.name} onChange={set('name')} required />}
        <input className={input} type="email" placeholder="Email" value={form.email} onChange={set('email')} required />
        <input className={input} type="password" placeholder="Password (min 8)" value={form.password} onChange={set('password')} required />
        {error && <p className="text-sm text-red-600">{error}</p>}
        <button className="w-full rounded-md bg-indigo-600 py-2 text-sm font-medium text-white">{mode === 'login' ? 'Log in' : 'Sign up'}</button>
        <button type="button" className="text-xs text-slate-500" onClick={() => setMode(mode === 'login' ? 'register' : 'login')}>
          {mode === 'login' ? 'Need an account? Register' : 'Have an account? Log in'}
        </button>
      </form>
    </div>
  )
}
