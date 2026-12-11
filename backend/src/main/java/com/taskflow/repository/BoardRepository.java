package com.taskflow.repository;

import com.taskflow.entity.Board;
import org.springframework.data.mongodb.repository.MongoRepository;




public interface BoardRepository extends MongoRepository<Board, String> {
    java.util.List<Board> findByWorkspaceId(String workspaceId);
    java.util.List<Board> findByOwnerIdOrMemberIdsContaining(String ownerId, String memberId);
}
