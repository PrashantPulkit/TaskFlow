package com.taskflow.controller;

import com.taskflow.dto.request.BoardListRequest;
import com.taskflow.dto.request.MoveListRequest;
import com.taskflow.entity.BoardList;
import com.taskflow.service.ListService;
import com.taskflow.util.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class ListController {
    private final ListService lists;
    public ListController(ListService lists) { this.lists = lists; }

    @GetMapping("/api/boards/{boardId}/lists")
    public List<BoardList> byBoard(@PathVariable String boardId) { return lists.byBoard(CurrentUser.id(), boardId); }
    @PostMapping("/api/boards/{boardId}/lists")
    public ResponseEntity<BoardList> create(@PathVariable String boardId, @Valid @RequestBody BoardListRequest r) { return ResponseEntity.status(HttpStatus.CREATED).body(lists.create(CurrentUser.id(), boardId, r)); }
    @PutMapping("/api/lists/{id}")
    public BoardList update(@PathVariable String id, @Valid @RequestBody BoardListRequest r) { return lists.update(CurrentUser.id(), id, r); }
    @DeleteMapping("/api/lists/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) { lists.delete(CurrentUser.id(), id); return ResponseEntity.noContent().build(); }
    @PatchMapping("/api/lists/{id}/position")
    public BoardList move(@PathVariable String id, @Valid @RequestBody MoveListRequest r) { return lists.move(CurrentUser.id(), id, r); }
}
