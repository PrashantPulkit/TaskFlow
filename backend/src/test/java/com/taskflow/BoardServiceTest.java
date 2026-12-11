package com.taskflow;

import com.taskflow.dto.request.BoardRequest;
import com.taskflow.entity.Board;
import com.taskflow.entity.Workspace;
import com.taskflow.entity.enums.Role;
import com.taskflow.exception.UnauthorizedException;
import com.taskflow.repository.BoardListRepository;
import com.taskflow.repository.BoardRepository;
import com.taskflow.repository.TaskRepository;
import com.taskflow.repository.WorkspaceRepository;
import com.taskflow.service.BoardService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BoardServiceTest {
    private BoardRepository boards;
    private BoardListRepository lists;
    private TaskRepository tasks;
    private WorkspaceRepository workspaces;
    private BoardService service;
    private Workspace workspace;

    @BeforeEach
    void setUp() {
        boards = mock(BoardRepository.class);
        lists = mock(BoardListRepository.class);
        tasks = mock(TaskRepository.class);
        workspaces = mock(WorkspaceRepository.class);
        service = new BoardService(boards, lists, tasks, workspaces);

        workspace = new Workspace();
        workspace.setId("workspace-1");
        workspace.setOwnerId("owner");
        Map<String, Role> members = new HashMap<>();
        members.put("owner", Role.OWNER);
        members.put("member", Role.MEMBER);
        members.put("viewer", Role.VIEWER);
        workspace.setMembers(members);
        when(workspaces.findById("workspace-1")).thenReturn(Optional.of(workspace));
        when(boards.save(any(Board.class))).thenAnswer(invocation -> {
            Board board = invocation.getArgument(0);
            board.setId("board-1");
            return board;
        });
        when(lists.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createsBoardWithDefaultListsAndWorkspaceMembers() {
        Board board = service.create("owner", new BoardRequest("Roadmap", "", "workspace-1", null, null));

        assertEquals("Roadmap", board.getName());
        assertTrue(board.getMemberIds().containsAll(workspace.getMembers().keySet()));
        verify(lists, times(5)).save(any());
    }

    @Test
    void preventsViewerFromCreatingBoard() {
        assertThrows(UnauthorizedException.class,
            () -> service.create("viewer", new BoardRequest("Roadmap", "", "workspace-1", null, null)));

        verify(boards, never()).save(any());
        verifyNoInteractions(lists);
    }

    @Test
    void workspaceMembersCanOpenBoardCreatedForWorkspace() {
        Board board = service.create("owner", new BoardRequest("Roadmap", "", "workspace-1", null, null));
        when(boards.findById(board.getId())).thenReturn(Optional.of(board));

        assertSame(board, service.get("member", board.getId()));
        assertSame(board, service.get("viewer", board.getId()));
    }
}
