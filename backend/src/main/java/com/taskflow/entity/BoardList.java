package com.taskflow.entity;

import lombok.Data;
import org.springframework.data.annotation.*;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;

@Data @Document("lists")
public class BoardList {
    @Id private String id;
    private String name;
    @Indexed private String boardId;
    private double position;
    @CreatedDate private Instant createdAt;
    @LastModifiedDate private Instant updatedAt;
}
