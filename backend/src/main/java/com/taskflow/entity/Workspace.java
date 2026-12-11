package com.taskflow.entity;

import com.taskflow.entity.enums.Role;
import lombok.Data;
import org.springframework.data.annotation.*;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;
import java.util.*;

@Data @Document("workspaces")
public class Workspace {
    @Id private String id;
    private String name;
    private String description;
    private String ownerId;
    private Map<String, Role> members = new HashMap<>(); // userId -> role
    @CreatedDate private Instant createdAt;
    @LastModifiedDate private Instant updatedAt;
}
