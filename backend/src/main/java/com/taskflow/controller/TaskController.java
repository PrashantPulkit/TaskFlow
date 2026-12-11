package com.taskflow.controller;

import com.taskflow.dto.request.*;
import com.taskflow.entity.Task;
import com.taskflow.service.TaskService;
import com.taskflow.util.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api")
public class TaskController {
    private final TaskService svc;
    public TaskController(TaskService svc) { this.svc = svc; }

    @PostMapping("/tasks") public ResponseEntity<Task> create(@Valid @RequestBody TaskRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(svc.create(CurrentUser.id(), r));
    }
    @PatchMapping("/tasks/{id}/move") public Task move(@PathVariable String id, @Valid @RequestBody MoveTaskRequest r) {
        return svc.move(CurrentUser.id(), id, r);
    }
    @GetMapping("/tasks/{id}") public Task get(@PathVariable String id) { return svc.get(CurrentUser.id(), id); }
    @PutMapping("/tasks/{id}") public Task update(@PathVariable String id, @Valid @RequestBody TaskRequest r) { return svc.update(CurrentUser.id(), id, r); }
    @DeleteMapping("/tasks/{id}") public ResponseEntity<Void> delete(@PathVariable String id) { svc.delete(CurrentUser.id(), id); return ResponseEntity.noContent().build(); }
    @GetMapping("/boards/{boardId}/tasks") public List<Task> byBoard(@PathVariable String boardId) { return svc.byBoard(CurrentUser.id(), boardId); }
    @GetMapping("/tasks/assigned-to-me") public List<Task> mine() { return svc.assignedTo(CurrentUser.id()); }
}
