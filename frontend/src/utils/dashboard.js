export function getOverdueCount(tasks, now = new Date()) {
  return tasks.filter((task) => task.dueDate && new Date(task.dueDate) < now).length
}

export function getUpcomingTasks(tasks, limit = 5) {
  return [...tasks]
    .filter((task) => task.dueDate)
    .sort((a, b) => new Date(a.dueDate) - new Date(b.dueDate))
    .slice(0, limit)
}

export function getWorkspaceBoards(boards, workspaceId) {
  return boards.filter((board) => board.workspaceId === workspaceId)
}
