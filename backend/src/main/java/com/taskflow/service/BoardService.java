package com.taskflow.service;

import com.taskflow.dto.request.BoardRequest;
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
import java.util.HashSet;
import java.util.Set;

@Service
public class BoardService {
    private final BoardRepository boards;
    private final BoardListRepository lists;
    private final TaskRepository tasks;
    private final WorkspaceRepository workspaces;

    public BoardService(BoardRepository boards, BoardListRepository lists, TaskRepository tasks, WorkspaceRepository workspaces) {
        this.boards = boards;
        this.lists = lists;
        this.tasks = tasks;
        this.workspaces = workspaces;
    }

    public Board create(String userId, BoardRequest r) {
        Workspace workspace = workspaces.findById(r.workspaceId())
            .orElseThrow(() -> new ResourceNotFoundException("Workspace not found"));
        Role role = workspace.getMembers().get(userId);
        if (role != Role.OWNER) throw new UnauthorizedException("Only workspace owners can create boards");

        Board board = new Board();
        board.setName(r.name().trim());
        board.setDescription(r.description());
        board.setWorkspaceId(r.workspaceId());
        board.setOwnerId(userId);
        board.setMemberIds(new HashSet<>(workspace.getMembers().keySet()));
        if (r.visibility() != null) board.setVisibility(r.visibility());
        if (r.backgroundColor() != null) board.setBackgroundColor(r.backgroundColor());
        board = boards.save(board);

        String[] defaults = {"Backlog", "To Do", "In Progress", "Review", "Done"};
        for (int i = 0; i < defaults.length; i++) {
            BoardList list = new BoardList();
            list.setName(defaults[i]);
            list.setBoardId(board.getId());
            list.setPosition((i + 1) * 1024d);
            lists.save(list);
        }
        return board;
    }

    public Board get(String userId, String id) {
        Board board = find(id);
        requireView(userId, board);
        return board;
    }

    public List<Board> byWorkspace(String userId, String workspaceId) {
        Workspace workspace = workspaces.findById(workspaceId)
            .orElseThrow(() -> new ResourceNotFoundException("Workspace not found"));
        if (!workspace.getMembers().containsKey(userId)) throw new UnauthorizedException("Workspace access denied");
        return boards.findByWorkspaceId(workspaceId);
    }

    public Board update(String userId, String id, BoardRequest r) {
        Board board = find(id);
        requireManage(userId, board);
        board.setName(r.name().trim());
        board.setDescription(r.description());
        if (r.visibility() != null) board.setVisibility(r.visibility());
        if (r.backgroundColor() != null) board.setBackgroundColor(r.backgroundColor());
        return boards.save(board);
    }

    public void delete(String userId, String id) {
        Board board = find(id);
        requireManage(userId, board);
        tasks.findByBoardId(id).forEach(tasks::delete);
        lists.findByBoardIdOrderByPositionAsc(id).forEach(lists::delete);
        boards.delete(board);
    }

    public Board addMember(String userId, String id, String memberId) {
        Board board = find(id);
        requireManage(userId, board);
        Workspace workspace = workspaces.findById(board.getWorkspaceId())
            .orElseThrow(() -> new ResourceNotFoundException("Workspace not found"));
        if (memberId == null || !workspace.getMembers().containsKey(memberId)) {
            throw new IllegalArgumentException("Board members must belong to its workspace");
        }
        board.getMemberIds().add(memberId);
        return boards.save(board);
    }

    private Board find(String id) {
        return boards.findById(id).orElseThrow(() -> new ResourceNotFoundException("Board not found"));
    }

    private void requireView(String userId, Board board) {
        Workspace workspace = workspaces.findById(board.getWorkspaceId()).orElse(null);
        boolean hasWorkspaceAccess = workspace != null && workspace.getMembers().containsKey(userId);
        boolean legacyAccess = workspace == null
            && (board.getMemberIds().contains(userId) || board.getOwnerId().equals(userId));
        if (!hasWorkspaceAccess && !legacyAccess) {
            throw new UnauthorizedException("Board access denied");
        }
    }

    private void requireManage(String userId, Board board) {
        Workspace workspace = workspaces.findById(board.getWorkspaceId()).orElse(null);
        Role role = workspace == null ? null : workspace.getMembers().get(userId);
        boolean legacyOwner = workspace == null && board.getOwnerId().equals(userId);
        if (role != Role.OWNER && !legacyOwner) {
            throw new UnauthorizedException("Only workspace owners can manage board settings");
        }
    }
}
