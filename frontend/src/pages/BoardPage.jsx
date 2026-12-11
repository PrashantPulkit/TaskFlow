import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { DndContext, DragOverlay, KeyboardSensor, PointerSensor, closestCorners, useDroppable, useSensor, useSensors } from '@dnd-kit/core'
import { SortableContext, sortableKeyboardCoordinates, useSortable, verticalListSortingStrategy } from '@dnd-kit/sortable'
import { CSS } from '@dnd-kit/utilities'
import { CalendarDays, GripVertical, Plus, Sparkles, Trash2, X } from 'lucide-react'
import api from '../api/client'

function Card({ card, onOpen }) {
  const { attributes, listeners, setNodeRef, transform, transition, isDragging } = useSortable({ id: card.id })
  return (
    <button ref={setNodeRef} style={{ transform: CSS.Transform.toString(transform), transition }}
      {...attributes} {...listeners} onClick={() => !isDragging && onOpen(card)}
      aria-label={`${card.title}. Drag to move or click to edit.`}
      className={`group w-full touch-none cursor-grab rounded-lg border border-slate-200 bg-white p-3 text-left shadow-sm transition-colors hover:border-slate-300 active:cursor-grabbing ${isDragging ? 'opacity-40' : ''}`}>
      <div className="mb-2 flex items-start justify-between gap-2">
        <span className="text-sm font-medium text-slate-800">{card.title}</span>
        <GripVertical size={16} aria-hidden="true" className="shrink-0 text-slate-300 group-hover:text-slate-500" />
      </div>
      <div className="flex flex-wrap items-center gap-1.5 text-[11px]">
        {card.priority && <span className={`rounded px-1.5 py-0.5 ${card.priority === 'URGENT' ? 'bg-red-100 text-red-700' : card.priority === 'HIGH' ? 'bg-orange-100 text-orange-700' : 'bg-slate-100 text-slate-600'}`}>{card.priority}</span>}
        {card.dueDate && <span className="flex items-center gap-1 text-slate-500"><CalendarDays size={11} />{new Date(card.dueDate).toLocaleDateString()}</span>}
        {(card.labels || []).map((label) => <span key={label} className="rounded bg-indigo-50 px-1.5 py-0.5 text-indigo-700">{label}</span>)}
      </div>
    </button>
  )
}

function Column({ list, cards, onOpen, onCreate, onRename, onDelete }) {
  const { setNodeRef, isOver } = useDroppable({ id: list.id })
  return (
    <div className={`w-72 shrink-0 rounded-xl border p-3 transition-colors ${isOver ? 'border-indigo-400 bg-indigo-50 ring-2 ring-indigo-200' : 'border-slate-200 bg-slate-100'}`}>
      <div className="mb-3 flex items-center justify-between">
        <button onClick={() => onRename(list)} className="text-sm font-semibold text-slate-700">{list.name} <span className="ml-1 text-xs font-normal text-slate-400">{cards.length}</span></button>
        <button onClick={() => onDelete(list)} className="text-slate-400 hover:text-red-600" title="Delete list"><Trash2 size={14} /></button>
      </div>
      <SortableContext items={cards.map((card) => card.id)} strategy={verticalListSortingStrategy}>
        <div ref={setNodeRef} className={`min-h-12 space-y-2 rounded-lg transition-colors ${isOver ? 'bg-indigo-100/70 p-1' : ''}`}>
          {cards.map((card) => <Card key={card.id} card={card} onOpen={onOpen} />)}
          {cards.length === 0 && <div className={`py-5 text-center text-xs ${isOver ? 'text-indigo-700' : 'text-slate-400'}`}>{isOver ? 'Drop task here' : 'Drop cards here'}</div>}
        </div>
      </SortableContext>
      <button onClick={() => onCreate(list)} className="mt-3 flex items-center gap-1 text-xs font-medium text-slate-500 hover:text-indigo-600"><Plus size={14} />Add task</button>
    </div>
  )
}

const emptyTask = { title: '', description: '', priority: 'MEDIUM', assigneeIds: [], labels: '', tags: '', startDate: '', dueDate: '' }

export default function BoardPage() {
  const { boardId } = useParams()
  const [board, setBoard] = useState(null)
  const [lists, setLists] = useState([])
  const [tasks, setTasks] = useState([])
  const [active, setActive] = useState(null)
  const [summary, setSummary] = useState(null)
  const [summaryLoading, setSummaryLoading] = useState(false)
  const [editor, setEditor] = useState(null)
  const [memberSearch, setMemberSearch] = useState('')
  const [memberMatches, setMemberMatches] = useState([])
  const [error, setError] = useState('')
  const sensors = useSensors(
    useSensor(PointerSensor, { activationConstraint: { distance: 5 } }),
    useSensor(KeyboardSensor, { coordinateGetter: sortableKeyboardCoordinates })
  )

  const load = async () => {
    try {
      const [boardResult, listsResult, tasksResult] = await Promise.all([
        api.get(`/boards/${boardId}`),
        api.get(`/boards/${boardId}/lists`),
        api.get(`/boards/${boardId}/tasks`)
      ])
      setBoard(boardResult.data)
      setLists(listsResult.data)
      setTasks(tasksResult.data)
    } catch (err) { setError(err.response?.data?.message || 'Unable to load board') }
  }
  useEffect(() => { load() }, [boardId])
  useEffect(() => {
    const query = memberSearch.trim()
    if (!query) { setMemberMatches([]); return undefined }
    const timer = window.setTimeout(() => {
      api.get('/users/search', { params: { email: query } })
        .then(({ data }) => setMemberMatches(data))
        .catch((err) => setError(err.response?.data?.message || 'Could not search workspace members'))
    }, 250)
    return () => window.clearTimeout(timer)
  }, [memberSearch])

  const findList = (id) => lists.find((list) => list.id === id)?.id
    || tasks.find((task) => task.id === id)?.listId

  const onDragEnd = async ({ active: dragged, over }) => {
    setActive(null)
    if (!over || dragged.id === over.id) return
    const from = findList(dragged.id)
    const to = lists.find((list) => list.id === over.id)?.id || tasks.find((task) => task.id === over.id)?.listId
    if (!from || !to) return
    const card = tasks.find((task) => task.id === dragged.id)
    if (!card) return
    const previous = tasks
    const target = tasks.filter((task) => task.listId === to && task.id !== card.id).sort((a, b) => a.position - b.position)
    const overIndex = target.findIndex((task) => task.id === over.id)
    let insertIndex = overIndex < 0 ? target.length : overIndex
    if (from === to && overIndex >= 0) {
      const source = tasks.filter((task) => task.listId === from).sort((a, b) => a.position - b.position)
      const oldIndex = source.findIndex((task) => task.id === card.id)
      const overOriginalIndex = source.findIndex((task) => task.id === over.id)
      if (oldIndex < overOriginalIndex) insertIndex = overIndex + 1
    }
    const before = target[insertIndex - 1]?.position ?? 0
    const after = target[insertIndex]?.position ?? before + 2048
    const position = (before + after) / 2
    setTasks(tasks.map((task) => task.id === card.id ? { ...task, listId: to, position } : task))
    try { await api.patch(`/tasks/${card.id}/move`, { listId: to, position }) }
    catch (err) { setTasks(previous); setError(err.response?.data?.message || 'Move could not be saved') }
  }

  const createList = async () => {
    const name = prompt('List name')
    if (!name?.trim()) return
    try { const { data } = await api.post(`/boards/${boardId}/lists`, { name }); setLists([...lists, data].sort((a, b) => a.position - b.position)) }
    catch (err) { setError(err.response?.data?.message || 'List could not be created') }
  }
  const renameList = async (list) => {
    const name = prompt('Rename list', list.name)
    if (!name?.trim() || name === list.name) return
    try { const { data } = await api.put(`/lists/${list.id}`, { name }); setLists(lists.map((item) => item.id === list.id ? data : item)) }
    catch (err) { setError(err.response?.data?.message || 'Rename failed') }
  }
  const deleteList = async (list) => {
    if (!window.confirm(`Delete "${list.name}" and its tasks?`)) return
    try {
      await api.delete(`/lists/${list.id}`)
      setLists(lists.filter((item) => item.id !== list.id))
      setTasks(tasks.filter((task) => task.listId !== list.id))
    } catch (err) { setError(err.response?.data?.message || 'List could not be deleted') }
  }
  const openTask = (task, listId) => {
    setMemberSearch('')
    setMemberMatches([])
    setEditor({ ...emptyTask, ...task, listId: task?.listId || listId,
      assigneeIds: task?.assigneeIds || [], labels: (task?.labels || []).join(', '), tags: (task?.tags || []).join(', '),
      startDate: task?.startDate?.slice(0, 10) || '', dueDate: task?.dueDate?.slice(0, 10) || '' })
  }
  const saveTask = async (event) => {
    event.preventDefault()
    const payload = { ...editor, boardId, assigneeIds: editor.assigneeIds,
      labels: editor.labels ? editor.labels.split(',').map((v) => v.trim()).filter(Boolean) : [],
      tags: editor.tags ? editor.tags.split(',').map((v) => v.trim()).filter(Boolean) : [],
      startDate: editor.startDate ? `${editor.startDate}T00:00:00Z` : null,
      dueDate: editor.dueDate ? `${editor.dueDate}T23:59:59Z` : null }
    delete payload.id
    try {
      const { data } = editor.id ? await api.put(`/tasks/${editor.id}`, payload) : await api.post('/tasks', payload)
      setTasks(editor.id ? tasks.map((task) => task.id === data.id ? data : task) : [...tasks, data])
      setEditor(null)
    } catch (err) { setError(err.response?.data?.message || 'Task could not be saved') }
  }
  const deleteTask = async () => {
    if (!window.confirm('Delete this task?')) return
    try {
      await api.delete(`/tasks/${editor.id}`)
      setTasks(tasks.filter((task) => task.id !== editor.id))
      setEditor(null)
    } catch (err) { setError(err.response?.data?.message || 'Task could not be deleted') }
  }
  const renameBoard = async () => {
    const name = window.prompt('Board name', board?.name || '')
    if (!name?.trim() || name.trim() === board?.name) return
    try {
      const { data } = await api.put(`/boards/${boardId}`, {
        name: name.trim(), description: board.description || '', workspaceId: board.workspaceId
      })
      setBoard(data)
    } catch (err) { setError(err.response?.data?.message || 'Board name could not be updated') }
  }
  const loadSummary = async () => {
    setSummaryLoading(true)
    try { setSummary((await api.post(`/boards/${boardId}/ai-summary`)).data) }
    catch (err) { setError(err.response?.data?.message || 'Could not generate summary') }
    finally { setSummaryLoading(false) }
  }

  return (
    <div className="min-h-screen bg-slate-50">
      <header className="flex h-14 items-center justify-between border-b bg-white px-5">
        <div><Link to="/" className="mr-3 text-sm text-slate-500 hover:text-indigo-600">← Home</Link><button onClick={renameBoard} className="font-semibold text-slate-800 hover:text-indigo-600">{board?.name || 'Board'} <span className="ml-1 text-xs text-slate-400">Edit</span></button></div>
        <button onClick={loadSummary} disabled={summaryLoading} className="flex items-center gap-2 rounded-md bg-violet-600 px-3 py-2 text-sm font-medium text-white disabled:opacity-60"><Sparkles size={15} />{summaryLoading ? 'Summarizing…' : 'AI Summary'}</button>
      </header>
      {error && <div className="mx-5 mt-3 flex items-center justify-between rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700"><span>{error}</span><div className="flex items-center gap-3"><button onClick={load} className="font-medium underline">Retry</button><button onClick={() => setError('')} aria-label="Dismiss error">×</button></div></div>}
      {summary && <div className="mx-5 mt-4 rounded-xl border border-violet-200 bg-violet-50 p-4">
        <div className="mb-1 text-xs font-semibold uppercase tracking-wide text-violet-600">{summary.aiGenerated ? 'AI-generated summary' : 'AI unavailable'}</div>
        <p className="text-sm text-slate-700">{summary.narrative}</p>
        <div className="mt-3 grid grid-cols-2 gap-2 text-xs sm:grid-cols-5">
          {[['Total', summary.total], ['Completed', summary.completed], ['Pending', summary.pending], ['Overdue', summary.overdue], ['High priority', summary.highPriority]].map(([label, value]) => <div key={label} className="rounded-lg bg-white p-2"><div className="text-slate-400">{label}</div><div className="font-semibold text-slate-800">{value}</div></div>)}
        </div>
        {!summary.aiGenerated && <button onClick={loadSummary} disabled={summaryLoading} className="mt-3 text-xs font-medium text-violet-700 hover:text-violet-900 disabled:opacity-50">{summaryLoading ? 'Retrying…' : 'Retry AI summary'}</button>}
      </div>}
      <main className="p-5">
        <div className="mb-3 flex items-center gap-1.5 text-xs text-slate-500"><GripVertical size={14} className="text-slate-400" />Drag cards between lists to update progress. Use the keyboard to move a focused card.</div>
        <DndContext sensors={sensors} collisionDetection={closestCorners}
          onDragStart={(event) => setActive(tasks.find((task) => task.id === event.active.id)?.title)}
          onDragCancel={() => setActive(null)} onDragEnd={onDragEnd}>
          <div className="flex gap-3 overflow-x-auto pb-6">
            {lists.map((list) => <Column key={list.id} list={list} cards={tasks.filter((task) => task.listId === list.id).sort((a, b) => a.position - b.position)} onOpen={openTask} onCreate={(item) => openTask(emptyTask, item.id)} onRename={renameList} onDelete={deleteList} />)}
            <button onClick={createList} className="h-12 w-72 shrink-0 rounded-xl border border-dashed border-slate-300 bg-white text-sm text-slate-500 hover:border-indigo-300 hover:text-indigo-600">+ Add another list</button>
          </div>
          <DragOverlay>{active ? <div className="flex w-72 items-start justify-between gap-2 rounded-lg border border-indigo-300 bg-white p-3 text-sm shadow-xl">{active}<GripVertical size={16} className="shrink-0 text-indigo-400" /></div> : null}</DragOverlay>
        </DndContext>
      </main>
      {editor && <div className="fixed inset-0 z-40 flex justify-end bg-slate-900/20" onMouseDown={(event) => event.target === event.currentTarget && setEditor(null)}>
        <form onSubmit={saveTask} className="h-full w-full max-w-md overflow-y-auto bg-white p-6 shadow-xl">
          <div className="mb-5 flex items-center justify-between"><h2 className="font-semibold">{editor.id ? 'Edit task' : 'Create task'}</h2><button type="button" onClick={() => setEditor(null)}><X size={18} /></button></div>
          <div className="space-y-4">
            <label className="block text-xs font-medium text-slate-600">Title<input className="mt-1 w-full rounded-md border px-3 py-2 text-sm" value={editor.title} onChange={(e) => setEditor({ ...editor, title: e.target.value })} required /></label>
            <label className="block text-xs font-medium text-slate-600">Description<textarea className="mt-1 min-h-24 w-full rounded-md border px-3 py-2 text-sm" value={editor.description || ''} onChange={(e) => setEditor({ ...editor, description: e.target.value })} /></label>
            <div className="grid grid-cols-2 gap-3">
              <label className="text-xs font-medium text-slate-600">Priority<select className="mt-1 w-full rounded-md border px-3 py-2 text-sm" value={editor.priority} onChange={(e) => setEditor({ ...editor, priority: e.target.value })}><option>LOW</option><option>MEDIUM</option><option>HIGH</option><option>URGENT</option></select></label>
              <label className="text-xs font-medium text-slate-600">List<select className="mt-1 w-full rounded-md border px-3 py-2 text-sm" value={editor.listId} onChange={(e) => setEditor({ ...editor, listId: e.target.value })}>{lists.map((list) => <option key={list.id} value={list.id}>{list.name}</option>)}</select></label>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <label className="text-xs font-medium text-slate-600">Start date<input type="date" className="mt-1 w-full rounded-md border px-3 py-2 text-sm" value={editor.startDate} onChange={(e) => setEditor({ ...editor, startDate: e.target.value })} /></label>
              <label className="text-xs font-medium text-slate-600">Due date<input type="date" className="mt-1 w-full rounded-md border px-3 py-2 text-sm" value={editor.dueDate} onChange={(e) => setEditor({ ...editor, dueDate: e.target.value })} /></label>
            </div>
            <label className="block text-xs font-medium text-slate-600">Labels<input className="mt-1 w-full rounded-md border px-3 py-2 text-sm" placeholder="Backend, UI" value={editor.labels} onChange={(e) => setEditor({ ...editor, labels: e.target.value })} /></label>
            <label className="block text-xs font-medium text-slate-600">Tags<input className="mt-1 w-full rounded-md border px-3 py-2 text-sm" placeholder="Sprint 1" value={editor.tags} onChange={(e) => setEditor({ ...editor, tags: e.target.value })} /></label>
            <label className="block text-xs font-medium text-slate-600">Assign workspace members
              <input className="mt-1 w-full rounded-md border px-3 py-2 text-sm" placeholder="Search by name or email" value={memberSearch} onChange={(e) => setMemberSearch(e.target.value)} />
            </label>
            {editor.assigneeIds.length > 0 && <div className="flex flex-wrap gap-1">{editor.assigneeIds.map((id) => {
              const member = memberMatches.find((item) => item.id === id)
              return <button key={id} type="button" onClick={() => setEditor({ ...editor, assigneeIds: editor.assigneeIds.filter((memberId) => memberId !== id) })} className="rounded-full bg-indigo-50 px-2 py-1 text-xs text-indigo-700">{member?.name || id.slice(0, 8)} ×</button>
            })}</div>}
            {memberMatches.length > 0 && <div className="max-h-36 overflow-y-auto rounded-md border">{memberMatches.map((member) => <label key={member.id} className="flex cursor-pointer items-center gap-2 border-b px-3 py-2 text-sm last:border-0 hover:bg-slate-50"><input type="checkbox" checked={editor.assigneeIds.includes(member.id)} onChange={(event) => setEditor({ ...editor, assigneeIds: event.target.checked ? [...editor.assigneeIds, member.id] : editor.assigneeIds.filter((id) => id !== member.id) })} /><span>{member.name}</span><span className="ml-auto text-xs text-slate-400">{member.email}</span></label>)}</div>}
            {memberSearch.trim() && memberMatches.length === 0 && <p className="text-xs text-slate-400">No matching registered users.</p>}
          </div>
          <div className="mt-6 flex items-center justify-between">
            {editor.id ? <button type="button" onClick={deleteTask} className="text-sm text-red-600">Delete</button> : <span />}
            <button className="rounded-md bg-indigo-600 px-4 py-2 text-sm font-medium text-white">{editor.id ? 'Save changes' : 'Create task'}</button>
          </div>
        </form>
      </div>}
    </div>
  )
}
