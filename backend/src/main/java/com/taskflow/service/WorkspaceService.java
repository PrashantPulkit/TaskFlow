package com.taskflow.service;

import com.taskflow.dto.request.WorkspaceRequest;
import com.taskflow.dto.request.MemberRequest;
import com.taskflow.entity.Workspace;
import com.taskflow.entity.User;
import com.taskflow.entity.enums.Role;
import com.taskflow.exception.ResourceNotFoundException;
import com.taskflow.exception.UnauthorizedException;
import com.taskflow.repository.UserRepository;
import com.taskflow.repository.WorkspaceRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class WorkspaceService {
    private final WorkspaceRepository repo;
    private final UserRepository users;
    public WorkspaceService(WorkspaceRepository repo, UserRepository users) { this.repo = repo; this.users = users; }

    public Workspace create(String userId, WorkspaceRequest r) {
        Workspace w = new Workspace();
        w.setName(r.name()); w.setDescription(r.description()); w.setOwnerId(userId);
        w.getMembers().put(userId, Role.OWNER);
        return repo.save(w);
    }
    public List<Workspace> listMine(String userId) {
        return repo.findAll().stream().filter(w -> w.getMembers().containsKey(userId) || w.getOwnerId().equals(userId)).toList();
    }
    public Workspace get(String userId, String id) {
        Workspace w = find(id);
        requireMember(userId, w);
        return w;
    }
    public Workspace update(String userId, String id, WorkspaceRequest r) {
        Workspace w = find(id);
        requireRole(userId, w, Role.OWNER);
        w.setName(r.name().trim());
        w.setDescription(r.description());
        return repo.save(w);
    }
    public void delete(String userId, String id) {
        Workspace w = find(id);
        requireRole(userId, w, Role.OWNER);
        repo.delete(w);
    }
    public Workspace addMember(String userId, String id, MemberRequest r) {
        Workspace w = find(id);
        requireRole(userId, w, Role.OWNER);
        User member = users.findByEmail(r.email().trim().toLowerCase())
            .orElseThrow(() -> new ResourceNotFoundException("Registered user not found"));
        w.getMembers().put(member.getId(), Role.MEMBER);
        return repo.save(w);
    }
    public Workspace removeMember(String userId, String id, String memberId) {
        Workspace w = find(id);
        requireRole(userId, w, Role.OWNER);
        if (memberId.equals(w.getOwnerId())) throw new IllegalArgumentException("Workspace owner cannot be removed");
        w.getMembers().remove(memberId);
        return repo.save(w);
    }
    private Workspace find(String id) { return repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Workspace not found")); }
    private void requireMember(String userId, Workspace w) {
        if (!w.getMembers().containsKey(userId)) throw new UnauthorizedException("Workspace access denied");
    }
    private void requireRole(String userId, Workspace w, Role role) {
        Role actual = w.getMembers().get(userId);
        if (role == Role.OWNER && actual != Role.OWNER) throw new UnauthorizedException("Only workspace owners can perform this action");
    }
}
