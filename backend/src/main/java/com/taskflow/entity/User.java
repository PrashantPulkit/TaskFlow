package com.taskflow.entity;

import lombok.Data;
import org.springframework.data.annotation.*;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;

@Data @Document("users")
public class User {
    @Id private String id;
    private String name;
    @Indexed(unique = true) private String email;
    private String passwordHash;
    private String avatarUrl;
    @CreatedDate private Instant createdAt;
    @LastModifiedDate private Instant updatedAt;
}
