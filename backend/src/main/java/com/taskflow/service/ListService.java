package com.taskflow.service;

import com.taskflow.dto.request.BoardListRequest;
import com.taskflow.dto.request.MoveListRequest;
import com.taskflow.entity.Board;
import com.taskflow.entity.BoardList;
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
public class ListService {
    private final BoardListRepository lists;
    private final BoardRepository boards;
    private final WorkspaceRepository workspaces;
    private final TaskRepository tasks;

    public ListService(BoardListRepository lists, BoardRepository boards, WorkspaceRepository workspaces, TaskRepository tasks) {
        this.lists = lists;
        this.boards = boards;
        this.workspaces = workspaces;
        this.tasks = tasks;
    }

    public List<BoardList> byBoard(String userId, String boardId) {
        requireView(userId, boardId);
        return lists.findByBoardIdOrderByPositionAsc(boardId);
    }
    public BoardList create(String userId, String boardId, BoardListRequest r) {
        requireEdit(userId, boardId);
        double position = lists.findByBoardIdOrderByPositionAsc(boardId).stream()
            .mapToDouble(BoardList::getPosition).max().orElse(0d) + 1024d;
        BoardList list = new BoardList();
        list.setBoardId(boardId);
        list.setName(r.name().trim());
        list.setPosition(position);
        return lists.save(list);
    }
    public BoardList update(String userId, String id, BoardListRequest r) {
        BoardList list = find(id);
        requireEdit(userId, list.getBoardId());
        list.setName(r.name().trim());
        return lists.save(list);
    }
    public void delete(String userId, String id) {
        BoardList list = find(id);
        requireEdit(userId, list.getBoardId());
        tasks.findByListIdOrderByPositionAsc(id).forEach(tasks::delete);
        lists.delete(list);
    }
    public BoardList move(String userId, String id, MoveListRequest r) {
        BoardList list = find(id);
        requireEdit(userId, list.getBoardId());
        list.setPosition(r.position());
        return lists.save(list);
    }
    private BoardList find(String id) {
        return lists.findById(id).orElseThrow(() -> new ResourceNotFoundException("List not found"));
    }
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
}
