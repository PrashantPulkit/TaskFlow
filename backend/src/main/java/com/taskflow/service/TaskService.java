package com.taskflow.service;

import com.taskflow.dto.request.*;
import com.taskflow.entity.Board;
import com.taskflow.entity.BoardList;
import com.taskflow.entity.Task;
import com.taskflow.entity.Workspace;
import com.taskflow.entity.enums.Role;
import com.taskflow.exception.ResourceNotFoundException;
import com.taskflow.exception.UnauthorizedException;
import com.taskflow.repository.BoardListRepository;
import com.taskflow.repository.BoardRepository;
import com.taskflow.repository.TaskRepository;
import com.taskflow.repository.WorkspaceRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class TaskService {
    private final TaskRepository tasks;
    private final BoardRepository boards;
    private final BoardListRepository lists;
    private final WorkspaceRepository workspaces;
    public TaskService(TaskRepository tasks, BoardRepository boards, BoardListRepository lists, WorkspaceRepository workspaces) {
        this.tasks = tasks; this.boards = boards; this.lists = lists; this.workspaces = workspaces;
    }

    public Task create(String userId, TaskRequest r) {
        requireEdit(userId, r.boardId());
        validateAssignees(r.boardId(), r.assigneeIds());
        BoardList list = lists.findById(r.listId()).orElseThrow(() -> new ResourceNotFoundException("List not found"));
        if (!list.getBoardId().equals(r.boardId())) throw new IllegalArgumentException("List does not belong to board");
        Task t = new Task();
        t.setTitle(r.title()); t.setDescription(r.description());
        t.setBoardId(r.boardId()); t.setListId(r.listId()); t.setCreatedBy(userId);
        if (r.assigneeIds() != null) t.setAssigneeIds(r.assigneeIds());
        if (r.priority() != null) t.setPriority(r.priority());
        if (r.labels() != null) t.setLabels(r.labels());
        if (r.tags() != null) t.setTags(r.tags());
        t.setStartDate(r.startDate());
        t.setDueDate(r.dueDate());
        double position = tasks.findByListIdOrderByPositionAsc(r.listId()).stream()
            .mapToDouble(Task::getPosition).max().orElse(0d) + 1024d;
        t.setPosition(position);
        return tasks.save(t);
    }
    public Task move(String userId, String id, MoveTaskRequest r) {
        Task t = tasks.findById(id).orElseThrow(() -> new ResourceNotFoundException("Task not found"));
        requireEdit(userId, t.getBoardId());
        BoardList list = lists.findById(r.listId()).orElseThrow(() -> new ResourceNotFoundException("List not found"));
        if (!list.getBoardId().equals(t.getBoardId())) throw new IllegalArgumentException("List does not belong to the task's board");
        t.setListId(r.listId()); t.setPosition(r.position());
        return tasks.save(t);
    }
    public Task get(String userId, String id) {
        Task t = tasks.findById(id).orElseThrow(() -> new ResourceNotFoundException("Task not found"));
        requireView(userId, t.getBoardId());
        return t;
    }
    public Task update(String userId, String id, TaskRequest r) {
        Task t = tasks.findById(id).orElseThrow(() -> new ResourceNotFoundException("Task not found"));
        requireEdit(userId, t.getBoardId());
        if (!t.getBoardId().equals(r.boardId())) throw new IllegalArgumentException("Board cannot be changed");
        validateAssignees(t.getBoardId(), r.assigneeIds());
        BoardList list = lists.findById(r.listId()).orElseThrow(() -> new ResourceNotFoundException("List not found"));
        if (!list.getBoardId().equals(t.getBoardId())) throw new IllegalArgumentException("List does not belong to board");
        double position = t.getPosition();
        if (!t.getListId().equals(r.listId())) {
            position = tasks.findByListIdOrderByPositionAsc(r.listId()).stream()
                .mapToDouble(Task::getPosition).max().orElse(0d) + 1024d;
        }
        t.setTitle(r.title()); t.setDescription(r.description()); t.setListId(r.listId()); t.setPosition(position);
        t.setAssigneeIds(r.assigneeIds() == null ? java.util.Set.of() : r.assigneeIds());
        t.setPriority(r.priority() == null ? t.getPriority() : r.priority());
        t.setLabels(r.labels() == null ? java.util.List.of() : r.labels());
        t.setTags(r.tags() == null ? java.util.List.of() : r.tags());
        t.setStartDate(r.startDate()); t.setDueDate(r.dueDate());
        return tasks.save(t);
    }
    public void delete(String userId, String id) {
        Task t = tasks.findById(id).orElseThrow(() -> new ResourceNotFoundException("Task not found"));
        requireEdit(userId, t.getBoardId());
        tasks.delete(t);
    }
    public List<Task> byBoard(String userId, String boardId) {
        requireView(userId, boardId);
        return tasks.findByBoardIdOrderByPositionAsc(boardId);
    }
    public List<Task> assignedTo(String userId) { return tasks.findByAssigneeIdsContaining(userId); }

    private void requireView(String userId, String boardId) {
        Board board = boards.findById(boardId).orElseThrow(() -> new ResourceNotFoundException("Board not found"));
        Workspace workspace = workspaces.findById(board.getWorkspaceId()).orElse(null);
        boolean hasWorkspaceAccess = workspace != null && workspace.getMembers().containsKey(userId);
        boolean legacyAccess = workspace == null
            && (board.getMemberIds().contains(userId) || board.getOwnerId().equals(userId));
        if (!hasWorkspaceAccess && !legacyAccess) {
            throw new UnauthorizedException("Board access denied");
        }
    }
    private void requireEdit(String userId, String boardId) {
        requireView(userId, boardId);
        Board board = boards.findById(boardId).orElseThrow();
        Workspace w = workspaces.findById(board.getWorkspaceId()).orElse(null);
        Role role = w == null ? null : w.getMembers().get(userId);
        if (role != Role.OWNER && role != Role.MEMBER && !(w == null && board.getOwnerId().equals(userId))) {
            throw new UnauthorizedException("Read-only board access");
        }
    }
    private void validateAssignees(String boardId, java.util.Set<String> assigneeIds) {
        if (assigneeIds == null || assigneeIds.isEmpty()) return;
        Board board = boards.findById(boardId).orElseThrow(() -> new ResourceNotFoundException("Board not found"));
        Workspace workspace = workspaces.findById(board.getWorkspaceId())
            .orElseThrow(() -> new ResourceNotFoundException("Workspace not found"));
        if (!workspace.getMembers().keySet().containsAll(assigneeIds)) {
            throw new IllegalArgumentException("Assignees must be members of this workspace");
        }
    }
}
