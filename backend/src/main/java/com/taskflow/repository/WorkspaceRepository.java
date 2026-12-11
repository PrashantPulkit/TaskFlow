package com.taskflow.repository;

import com.taskflow.entity.Workspace;
import org.springframework.data.mongodb.repository.MongoRepository;




public interface WorkspaceRepository extends MongoRepository<Workspace, String> {
    java.util.List<Workspace> findByOwnerId(String ownerId);
}
