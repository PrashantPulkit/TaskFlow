import { Navigate, Route, Routes } from 'react-router-dom'
import { useAuth } from './context/AuthContext'
import Login from './pages/Login'
import Dashboard from './pages/Dashboard'
import BoardPage from './pages/BoardPage'

function Private({ children }) {
  const { user, loading } = useAuth()
  if (loading) return <div className="p-8 text-slate-500">Loading… (the server may be waking up)</div>
  return user ? children : <Navigate to="/login" replace />
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route path="/" element={<Private><Dashboard /></Private>} />
      <Route path="/boards/:boardId" element={<Private><BoardPage /></Private>} />
    </Routes>
  )
}
