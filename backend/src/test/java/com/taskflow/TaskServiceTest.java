package com.taskflow;

import com.taskflow.dto.request.TaskRequest;
import com.taskflow.entity.Board;
import com.taskflow.entity.BoardList;
import com.taskflow.entity.Task;
import com.taskflow.entity.Workspace;
import com.taskflow.entity.enums.Priority;
import com.taskflow.entity.enums.Role;
import com.taskflow.exception.UnauthorizedException;
import com.taskflow.repository.BoardListRepository;
import com.taskflow.repository.BoardRepository;
import com.taskflow.repository.TaskRepository;
import com.taskflow.repository.WorkspaceRepository;
import com.taskflow.service.TaskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TaskServiceTest {
    private TaskRepository tasks;
    private BoardListRepository lists;
    private BoardRepository boards;
    private WorkspaceRepository workspaces;
    private TaskService service;

    @BeforeEach
    void setUp() {
        tasks = mock(TaskRepository.class);
        lists = mock(BoardListRepository.class);
        boards = mock(BoardRepository.class);
        workspaces = mock(WorkspaceRepository.class);
        service = new TaskService(tasks, boards, lists, workspaces);

        Board board = new Board();
        board.setId("board-1");
        board.setWorkspaceId("workspace-1");
        board.setOwnerId("owner");
        board.setMemberIds(Set.of("owner"));
        when(boards.findById("board-1")).thenReturn(Optional.of(board));

        Workspace workspace = new Workspace();
        workspace.setMembers(Map.of("owner", Role.OWNER, "viewer", Role.VIEWER));
        when(workspaces.findById("workspace-1")).thenReturn(Optional.of(workspace));

        BoardList list = new BoardList();
        list.setId("todo-list");
        list.setBoardId("board-1");
        when(lists.findById("todo-list")).thenReturn(Optional.of(list));
        Task existing = new Task();
        existing.setPosition(1024);
        when(tasks.findByListIdOrderByPositionAsc("todo-list")).thenReturn(List.of(existing));
        when(tasks.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createsTaskAtEndOfListAndPreservesFields() {
        TaskRequest request = new TaskRequest("Ship feature", "Release work", "board-1", "todo-list",
            Set.of("owner"), Priority.HIGH, List.of("release"), List.of("sprint"), null, null);

        Task result = service.create("owner", request);

        assertEquals("Ship feature", result.getTitle());
        assertEquals(2048, result.getPosition());
        assertEquals(Set.of("owner"), result.getAssigneeIds());
        assertEquals(Priority.HIGH, result.getPriority());
        assertEquals(List.of("release"), result.getLabels());
    }

    @Test
    void preventsViewerFromCreatingTasks() {
        TaskRequest request = new TaskRequest("Do not create", null, "board-1", "todo-list",
            Set.of(), null, null, null, null, null);

        assertThrows(UnauthorizedException.class, () -> service.create("viewer", request));
        verify(tasks, never()).save(any());
    }

    @Test
    void rejectsListFromAnotherBoard() {
        BoardList foreignList = new BoardList();
        foreignList.setId("foreign-list");
        foreignList.setBoardId("board-2");
        when(lists.findById("foreign-list")).thenReturn(Optional.of(foreignList));
        TaskRequest request = new TaskRequest("Wrong list", null, "board-1", "foreign-list",
            Set.of(), null, null, null, null, null);

        assertThrows(IllegalArgumentException.class, () -> service.create("owner", request));
        verify(tasks, never()).save(any());
    }
}
