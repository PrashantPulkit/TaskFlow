import test from 'node:test'
import assert from 'node:assert/strict'
import { getOverdueCount, getUpcomingTasks, getWorkspaceBoards } from '../src/utils/dashboard.js'

test('overdue count ignores missing and future due dates', () => {
  const tasks = [
    { dueDate: '2020-01-01T00:00:00Z' },
    { dueDate: '2030-01-01T00:00:00Z' },
    { dueDate: null }
  ]

  assert.equal(getOverdueCount(tasks, new Date('2025-01-01T00:00:00Z')), 1)
})

test('upcoming tasks are date-sorted, limited and do not mutate source tasks', () => {
  const tasks = [
    { id: 'later', dueDate: '2025-03-01T00:00:00Z' },
    { id: 'undated', dueDate: null },
    { id: 'sooner', dueDate: '2025-02-01T00:00:00Z' }
  ]

  assert.deepEqual(getUpcomingTasks(tasks, 1).map((task) => task.id), ['sooner'])
  assert.deepEqual(tasks.map((task) => task.id), ['later', 'undated', 'sooner'])
})

test('workspace boards are filtered by workspace id', () => {
  const boards = [
    { id: 'one', workspaceId: 'workspace-a' },
    { id: 'two', workspaceId: 'workspace-b' }
  ]

  assert.deepEqual(getWorkspaceBoards(boards, 'workspace-a').map((board) => board.id), ['one'])
})
