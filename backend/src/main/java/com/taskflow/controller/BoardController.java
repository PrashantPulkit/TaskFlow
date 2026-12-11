package com.taskflow.controller;

import com.taskflow.dto.request.BoardRequest;
import com.taskflow.entity.Board;
import com.taskflow.service.BoardService;
import com.taskflow.util.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/boards")
public class BoardController {
    private final BoardService boards;
    public BoardController(BoardService boards) { this.boards = boards; }

    @GetMapping("/{id}") public Board get(@PathVariable String id) { return boards.get(CurrentUser.id(), id); }
    @GetMapping public List<Board> byWorkspace(@RequestParam String workspaceId) { return boards.byWorkspace(CurrentUser.id(), workspaceId); }
    @PostMapping public ResponseEntity<Board> create(@Valid @RequestBody BoardRequest r) { return ResponseEntity.status(HttpStatus.CREATED).body(boards.create(CurrentUser.id(), r)); }
    @PutMapping("/{id}") public Board update(@PathVariable String id, @Valid @RequestBody BoardRequest r) { return boards.update(CurrentUser.id(), id, r); }
    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable String id) { boards.delete(CurrentUser.id(), id); return ResponseEntity.noContent().build(); }
    @PostMapping("/{id}/members") public Board addMember(@PathVariable String id, @RequestBody Map<String, String> body) { return boards.addMember(CurrentUser.id(), id, body.get("userId")); }
}
