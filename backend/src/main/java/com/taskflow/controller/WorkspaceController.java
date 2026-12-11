package com.taskflow.controller;

import com.taskflow.dto.request.WorkspaceRequest;
import com.taskflow.dto.request.MemberRequest;
import com.taskflow.entity.Workspace;
import com.taskflow.service.WorkspaceService;
import com.taskflow.util.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/workspaces")
public class WorkspaceController {
    private final WorkspaceService svc;
    public WorkspaceController(WorkspaceService svc) { this.svc = svc; }

    @GetMapping public List<Workspace> list() { return svc.listMine(CurrentUser.id()); }
    @PostMapping public ResponseEntity<Workspace> create(@Valid @RequestBody WorkspaceRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(svc.create(CurrentUser.id(), r));
    }
    @GetMapping("/{id}") public Workspace get(@PathVariable String id) { return svc.get(CurrentUser.id(), id); }
    @PutMapping("/{id}") public Workspace update(@PathVariable String id, @Valid @RequestBody WorkspaceRequest r) { return svc.update(CurrentUser.id(), id, r); }
    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable String id) { svc.delete(CurrentUser.id(), id); return ResponseEntity.noContent().build(); }
    @PostMapping("/{id}/members") public Workspace addMember(@PathVariable String id, @Valid @RequestBody MemberRequest r) { return svc.addMember(CurrentUser.id(), id, r); }
    @DeleteMapping("/{id}/members/{userId}") public Workspace removeMember(@PathVariable String id, @PathVariable String userId) { return svc.removeMember(CurrentUser.id(), id, userId); }
}
