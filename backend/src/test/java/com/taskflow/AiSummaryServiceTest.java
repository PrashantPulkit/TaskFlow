package com.taskflow;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflow.entity.Board;
import com.taskflow.entity.BoardList;
import com.taskflow.entity.Task;
import com.taskflow.entity.Workspace;
import com.taskflow.entity.enums.Priority;
import com.taskflow.exception.GeminiUnavailableException;
import com.taskflow.exception.UnauthorizedException;
import com.taskflow.repository.BoardListRepository;
import com.taskflow.repository.BoardRepository;
import com.taskflow.repository.TaskRepository;
import com.taskflow.repository.WorkspaceRepository;
import com.taskflow.service.AiSummaryService;
import com.taskflow.service.GeminiSummaryClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.Map;
import com.taskflow.entity.enums.Role;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class AiSummaryServiceTest {
    private TaskRepository tasks;
    private BoardListRepository lists;
    private BoardRepository boards;
    private WorkspaceRepository workspaces;
    private GeminiSummaryClient gemini;
    private AiSummaryService service;

    @BeforeEach
    void setUp() {
        tasks = mock(TaskRepository.class);
        lists = mock(BoardListRepository.class);
        boards = mock(BoardRepository.class);
        workspaces = mock(WorkspaceRepository.class);
        gemini = mock(GeminiSummaryClient.class);
        service = new AiSummaryService(tasks, lists, boards, workspaces, gemini, new ObjectMapper());

        Board board = new Board();
        board.setId("board-1");
        board.setName("Release");
        board.setOwnerId("user-1");
        board.setWorkspaceId("workspace-1");
        board.setMemberIds(Set.of("user-1"));
        when(boards.findById("board-1")).thenReturn(Optional.of(board));
        Workspace workspace = new Workspace();
        workspace.setMembers(Map.of("user-1", Role.OWNER));
        when(workspaces.findById("workspace-1")).thenReturn(Optional.of(workspace));

        BoardList done = new BoardList();
        done.setId("done-list");
        done.setName("Done");
        BoardList todo = new BoardList();
        todo.setId("todo-list");
        todo.setName("To Do");
        when(lists.findByBoardIdOrderByPositionAsc("board-1")).thenReturn(List.of(done, todo));

        Task complete = new Task();
        complete.setListId("done-list");
        Task overdue = new Task();
        overdue.setListId("todo-list");
        overdue.setPriority(Priority.HIGH);
        overdue.setDueDate(Instant.parse("2020-01-01T00:00:00Z"));
        when(tasks.findByBoardId("board-1")).thenReturn(List.of(complete, overdue));
    }

    @Test
    void returnsStatisticsAndAiNarrative() {
        when(gemini.summarize(anyString())).thenReturn("Release is at risk due to one overdue item.");

        var result = service.summarize("user-1", "board-1");

        assertEquals(2, result.total());
        assertEquals(1, result.completed());
        assertEquals(1, result.pending());
        assertEquals(1, result.overdue());
        assertEquals(1, result.highPriority());
        assertTrue(result.aiGenerated());
        assertEquals("Release is at risk due to one overdue item.", result.narrative());

        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(gemini).summarize(prompt.capture());
        assertTrue(prompt.getValue().contains("\"total\":2"));
        assertFalse(prompt.getValue().contains("user-1"));
    }

    @Test
    void reportsAiUnavailableButPreservesCalculatedStatistics() {
        when(gemini.summarize(anyString())).thenThrow(new GeminiUnavailableException("Gemini failed after 3 attempts"));

        var result = service.summarize("user-1", "board-1");

        assertFalse(result.aiGenerated());
        assertEquals("AI is unreachable right now. Please try again later.", result.narrative());
        assertEquals(2, result.total());
        assertEquals(1, result.overdue());
    }

    @Test
    void rejectsUsersWithoutBoardAccess() {
        assertThrows(UnauthorizedException.class, () -> service.summarize("other-user", "board-1"));
        verifyNoInteractions(gemini);
    }
}
