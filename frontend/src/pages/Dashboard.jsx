import { useCallback, useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { LayoutDashboard, ListTodo, Folder, Settings, Plus, Users, Trash2 } from 'lucide-react'
import api from '../api/client'
import { useAuth } from '../context/AuthContext'
import { getOverdueCount, getUpcomingTasks, getWorkspaceBoards } from '../utils/dashboard'

const navigation = [
  { id: 'dashboard', label: 'Dashboard', Icon: LayoutDashboard },
  { id: 'tasks', label: 'My Tasks', Icon: ListTodo },
  { id: 'workspaces', label: 'Workspaces', Icon: Folder },
  { id: 'settings', label: 'Settings', Icon: Settings }
]

export default function Dashboard() {
  const { user, logout } = useAuth()
  const [section, setSection] = useState('dashboard')
  const [workspaces, setWorkspaces] = useState([])
  const [boards, setBoards] = useState([])
  const [tasks, setTasks] = useState([])
  const [dialog, setDialog] = useState(null)
  const [form, setForm] = useState({ name: '', description: '', email: '' })
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')

  const load = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const [workspaceResult, taskResult] = await Promise.all([
        api.get('/workspaces'),
        api.get('/tasks/assigned-to-me')
      ])
      const workspaceList = workspaceResult.data
      const boardResults = await Promise.all(workspaceList.map((workspace) =>
        api.get('/boards', { params: { workspaceId: workspace.id } })))
      setWorkspaces(workspaceList)
      setBoards(boardResults.flatMap((result) => result.data))
      setTasks(taskResult.data)
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to load your TaskFlow data. Check that the backend and database are available.')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => { load() }, [load])

  const openDialog = (type, workspaceId = null) => {
    setError('')
    setForm({ name: '', description: '', email: '' })
    setDialog({ type, workspaceId })
  }
  const submitDialog = async (event) => {
    event.preventDefault()
    setSaving(true)
    setError('')
    try {
      if (dialog.type === 'workspace') {
        await api.post('/workspaces', { name: form.name.trim(), description: form.description.trim() })
      } else if (dialog.type === 'board') {
        await api.post('/boards', { name: form.name.trim(), description: form.description.trim(), workspaceId: dialog.workspaceId })
      } else if (dialog.type === 'member') {
        await api.post(`/workspaces/${dialog.workspaceId}/members`, { email: form.email.trim() })
      }
      setDialog(null)
      await load()
    } catch (err) {
      setError(err.response?.data?.message || 'That action could not be completed.')
    } finally {
      setSaving(false)
    }
  }

  const deleteBoard = async (board) => {
    if (!window.confirm(`Delete "${board.name}" and its lists?`)) return
    try {
      await api.delete(`/boards/${board.id}`)
      await load()
    } catch (err) { setError(err.response?.data?.message || 'Board could not be deleted.') }
  }

  const boardById = useMemo(() => new Map(boards.map((board) => [board.id, board])), [boards])
  const overdue = getOverdueCount(tasks)
  const upcoming = getUpcomingTasks(tasks)

  const renderNav = () => navigation.map(({ id, label, Icon }) => (
    <button key={id} onClick={() => setSection(id)}
      className={`flex items-center gap-2 rounded-md px-2.5 py-2 text-sm ${section === id ? 'bg-indigo-50 font-medium text-indigo-700' : 'text-slate-600 hover:bg-slate-100'}`}>
      <Icon size={16} />{label}
    </button>
  ))

  return (
    <div className="flex min-h-screen bg-slate-50">
      <aside className="hidden w-56 shrink-0 border-r bg-white p-4 md:block">
        <Link to="/" className="mb-5 block px-2 text-lg font-bold text-indigo-600">TaskFlow</Link>
        <nav className="space-y-1">{renderNav()}</nav>
        <div className="mt-7 flex items-center justify-between px-2">
          <span className="truncate text-xs text-slate-500">{user?.email}</span>
          <button onClick={logout} className="text-xs text-slate-500 hover:text-slate-900">Log out</button>
        </div>
      </aside>
      <main className="min-w-0 flex-1">
        <header className="flex h-14 items-center justify-between border-b bg-white px-5 md:px-7">
          <span className="text-sm font-medium capitalize text-slate-500">{navigation.find((item) => item.id === section)?.label}</span>
          <button onClick={logout} className="text-sm text-slate-600 hover:text-slate-900 md:hidden">Log out</button>
        </header>
        <nav className="flex gap-1 overflow-x-auto border-b bg-white px-3 py-2 md:hidden">{renderNav()}</nav>
        <div className="mx-auto max-w-6xl p-5 md:p-7">
          {error && <div className="mb-4 flex items-center justify-between rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700"><span>{error}</span><button onClick={() => setError('')} aria-label="Dismiss error">×</button></div>}
          {loading ? <div className="rounded-xl border bg-white p-8 text-center text-sm text-slate-500">Loading your workspace…</div> : (
            <>
              {section === 'dashboard' && <>
                <div className="mb-6 flex items-end justify-between">
                  <div><h1 className="text-2xl font-semibold text-slate-900">Welcome, {user?.name}</h1><p className="mt-1 text-sm text-slate-500">Here is what is happening across your workspaces.</p></div>
                  <button onClick={() => openDialog('workspace')} className="flex items-center gap-1 rounded-md bg-indigo-600 px-3 py-2 text-sm font-medium text-white"><Plus size={15} />Workspace</button>
                </div>
                <div className="mb-6 grid grid-cols-2 gap-3 lg:grid-cols-4">
                  {[['Workspaces', workspaces.length], ['Boards', boards.length], ['Assigned tasks', tasks.length], ['Overdue', overdue]].map(([label, value]) => <div key={label} className="rounded-xl border bg-white p-4"><div className="text-xs text-slate-500">{label}</div><div className="mt-1 text-2xl font-semibold text-slate-900">{value}</div></div>)}
                </div>
                <div className="grid gap-5 lg:grid-cols-3">
                  <section className="rounded-xl border bg-white p-4 lg:col-span-2">
                    <div className="mb-3 flex items-center justify-between"><h2 className="font-semibold text-slate-800">Recent boards</h2><button onClick={() => setSection('workspaces')} className="text-xs font-medium text-indigo-600">Browse workspaces</button></div>
                    {boards.length ? <div className="grid gap-3 sm:grid-cols-2">{boards.slice(0, 6).map((board) => <Link key={board.id} to={`/boards/${board.id}`} className="rounded-lg border p-4 hover:border-indigo-300 hover:shadow-sm"><div className="mb-5 h-2 w-10 rounded" style={{ backgroundColor: board.backgroundColor || '#6366f1' }} /><div className="font-medium text-slate-800">{board.name}</div><p className="mt-1 truncate text-xs text-slate-500">{board.description || 'Kanban board'}</p></Link>)}</div> : <EmptyState text="No boards yet. Open Workspaces and create a board to start planning." onClick={() => setSection('workspaces')} action="Go to workspaces" />}
                  </section>
                  <section className="rounded-xl border bg-white p-4"><h2 className="mb-3 font-semibold text-slate-800">Upcoming tasks</h2>{upcoming.length ? <TaskList tasks={upcoming} boardById={boardById} /> : <p className="py-8 text-center text-sm text-slate-400">Tasks assigned to you will appear here.</p>}</section>
                  <section className="rounded-xl border bg-white p-4 lg:col-span-3">
                    <div className="mb-3 flex items-center justify-between"><h2 className="font-semibold text-slate-800">Workspaces</h2><button onClick={() => setSection('workspaces')} className="text-xs font-medium text-indigo-600">View all</button></div>
                    {workspaces.length ? <div className="flex flex-wrap gap-2">{workspaces.map((workspace) => <button key={workspace.id} onClick={() => setSection('workspaces')} className="rounded-lg border px-3 py-2 text-sm text-slate-700 hover:border-indigo-300">{workspace.name}</button>)}</div> : <p className="text-sm text-slate-400">Create a workspace to get started.</p>}
                  </section>
                </div>
              </>}

              {section === 'workspaces' && <section>
                <div className="mb-6 flex items-end justify-between"><div><h1 className="text-2xl font-semibold text-slate-900">Workspaces</h1><p className="mt-1 text-sm text-slate-500">Create boards, invite teammates, and manage projects.</p></div><button onClick={() => openDialog('workspace')} className="flex items-center gap-1 rounded-md bg-indigo-600 px-3 py-2 text-sm font-medium text-white"><Plus size={15} />New workspace</button></div>
                {workspaces.length ? <div className="space-y-4">{workspaces.map((workspace) => {
                  const workspaceBoards = getWorkspaceBoards(boards, workspace.id)
                  const isOwner = workspace.ownerId === user?.id
                  return <div key={workspace.id} className="rounded-xl border bg-white p-4">
                    <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
                      <div><h2 className="font-semibold text-slate-800">{workspace.name}</h2><p className="mt-1 text-xs text-slate-500">{workspace.description || 'Workspace'} · {Object.keys(workspace.members || {}).length} member(s)</p></div>
                      <div className="flex gap-2">
                        {isOwner && <button onClick={() => openDialog('member', workspace.id)} className="flex items-center gap-1 rounded-md border px-2.5 py-1.5 text-xs text-slate-600 hover:border-indigo-300"><Users size={14} />Invite member</button>}
                        {isOwner && <button onClick={() => openDialog('board', workspace.id)} className="flex items-center gap-1 rounded-md bg-indigo-600 px-2.5 py-1.5 text-xs text-white"><Plus size={14} />New board</button>}
                      </div>
                    </div>
                    {workspaceBoards.length ? <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">{workspaceBoards.map((board) => <div key={board.id} className="group relative rounded-lg border p-3 hover:border-indigo-300">
                      <Link to={`/boards/${board.id}`} className="block pr-8"><div className="mb-3 h-2 w-10 rounded" style={{ backgroundColor: board.backgroundColor || '#6366f1' }} /><div className="font-medium text-slate-800">{board.name}</div><p className="mt-1 truncate text-xs text-slate-500">{board.description || 'Open board'}</p></Link>
                      {isOwner && <button onClick={() => deleteBoard(board)} className="absolute right-3 top-3 text-slate-400 opacity-0 hover:text-red-600 group-hover:opacity-100" title="Delete board"><Trash2 size={14} /></button>}
                    </div>)}</div> : isOwner ? <EmptyState text="This workspace has no boards yet." onClick={() => openDialog('board', workspace.id)} action="Create its first board" /> : <p className="text-sm text-slate-400">This workspace has no boards yet. Ask its owner to create one.</p>}
                  </div>
                })}</div> : <EmptyState text="Create a workspace before you create your first board." onClick={() => openDialog('workspace')} action="Create workspace" />}
              </section>}

              {section === 'tasks' && <section>
                <div className="mb-6"><h1 className="text-2xl font-semibold text-slate-900">My Tasks</h1><p className="mt-1 text-sm text-slate-500">Tasks assigned to your account across your boards.</p></div>
                {tasks.length ? <div className="space-y-2">{tasks.map((task) => <div key={task.id} className="flex items-center justify-between gap-4 rounded-xl border bg-white p-4"><div className="min-w-0"><div className="truncate font-medium text-slate-800">{task.title}</div><div className="mt-1 text-xs text-slate-500">{task.priority} {task.dueDate ? `· Due ${new Date(task.dueDate).toLocaleDateString()}` : ''}</div></div><Link to={`/boards/${task.boardId}`} className="shrink-0 rounded-md border px-3 py-1.5 text-xs text-indigo-600 hover:bg-indigo-50">{boardById.get(task.boardId)?.name || 'Open board'} →</Link></div>)}</div> : <EmptyState text="You don't have any assigned tasks yet. Open a board and assign a task to yourself." onClick={() => setSection('workspaces')} action="Browse boards" />}
              </section>}

              {section === 'settings' && <section className="max-w-2xl">
                <div className="mb-6"><h1 className="text-2xl font-semibold text-slate-900">Settings</h1><p className="mt-1 text-sm text-slate-500">Your account information and session controls.</p></div>
                <div className="rounded-xl border bg-white p-5"><h2 className="mb-4 font-semibold text-slate-800">Profile</h2><dl className="space-y-3 text-sm"><div><dt className="text-xs text-slate-500">Name</dt><dd className="mt-1 text-slate-800">{user?.name}</dd></div><div><dt className="text-xs text-slate-500">Email</dt><dd className="mt-1 text-slate-800">{user?.email}</dd></div></dl><button onClick={logout} className="mt-6 rounded-md border border-red-200 px-3 py-2 text-sm text-red-600 hover:bg-red-50">Log out</button></div>
              </section>}
            </>
          )}
        </div>
      </main>
      {dialog && <div className="fixed inset-0 z-40 flex items-center justify-center bg-slate-900/30 p-4" onMouseDown={(event) => event.target === event.currentTarget && setDialog(null)}>
        <form onSubmit={submitDialog} className="w-full max-w-md rounded-xl bg-white p-5 shadow-xl">
          <div className="mb-4 flex items-center justify-between"><h2 className="font-semibold text-slate-800">{dialog.type === 'workspace' ? 'Create workspace' : dialog.type === 'board' ? 'Create board' : 'Invite a teammate'}</h2><button type="button" onClick={() => setDialog(null)} className="text-slate-400 hover:text-slate-700">×</button></div>
          {dialog.type === 'member' ? <label className="block text-xs font-medium text-slate-600">Registered member email<input autoFocus type="email" required value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} placeholder="teammate@example.com" className="mt-1 w-full rounded-md border px-3 py-2 text-sm" /></label> : <>
            <label className="mb-3 block text-xs font-medium text-slate-600">Name<input autoFocus required value={form.name} onChange={(event) => setForm({ ...form, name: event.target.value })} className="mt-1 w-full rounded-md border px-3 py-2 text-sm" /></label>
            <label className="block text-xs font-medium text-slate-600">Description (optional)<textarea value={form.description} onChange={(event) => setForm({ ...form, description: event.target.value })} className="mt-1 min-h-20 w-full rounded-md border px-3 py-2 text-sm" /></label>
          </>}
          {error && <p className="mt-3 text-sm text-red-600">{error}</p>}
          <div className="mt-5 flex justify-end gap-2"><button type="button" onClick={() => setDialog(null)} className="rounded-md border px-3 py-2 text-sm text-slate-600">Cancel</button><button disabled={saving} className="rounded-md bg-indigo-600 px-3 py-2 text-sm font-medium text-white disabled:opacity-60">{saving ? 'Saving…' : 'Save'}</button></div>
        </form>
      </div>}
    </div>
  )
}

function TaskList({ tasks, boardById }) {
  return <div className="space-y-2">{tasks.map((task) => <Link key={task.id} to={`/boards/${task.boardId}`} className="block rounded-lg border p-3 hover:border-indigo-300"><div className="truncate text-sm font-medium text-slate-800">{task.title}</div><div className="mt-1 text-xs text-slate-500">{boardById.get(task.boardId)?.name || task.priority} · {new Date(task.dueDate).toLocaleDateString()}</div></Link>)}</div>
}

function EmptyState({ text, onClick, action }) {
  return <div className="rounded-xl border border-dashed bg-white px-5 py-10 text-center"><p className="text-sm text-slate-500">{text}</p>{action && <button onClick={onClick} className="mt-3 text-sm font-medium text-indigo-600 hover:text-indigo-700">{action} →</button>}</div>
}
