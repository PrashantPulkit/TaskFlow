package com.taskflow.entity;

import lombok.Data;
import org.springframework.data.annotation.*;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;
import java.util.*;

@Data @Document("boards")
public class Board {
    @Id private String id;
    private String name;
    private String description;
    private String workspaceId;
    private String ownerId;
    private Set<String> memberIds = new HashSet<>();
    private String visibility = "PRIVATE";
    private String backgroundColor = "#f4f5f7";
    @CreatedDate private Instant createdAt;
    @LastModifiedDate private Instant updatedAt;
}
