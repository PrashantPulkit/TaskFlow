package com.taskflow.entity;

import com.taskflow.entity.enums.Priority;
import lombok.Data;
import org.springframework.data.annotation.*;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;
import java.util.*;

@Data @Document("tasks")
public class Task {
    @Id private String id;
    private String title;
    private String description;
    @Indexed private String boardId;
    @Indexed private String listId;
    private double position; // fractional indexing: midpoint between neighbours
    private String createdBy;
    private Set<String> assigneeIds = new HashSet<>();
    private Priority priority = Priority.MEDIUM;
    private String status;
    private List<String> labels = new ArrayList<>();
    private List<String> tags = new ArrayList<>();
    private Instant dueDate;
    private Instant startDate;
    private List<ChecklistItem> checklist = new ArrayList<>();
    private List<String> attachmentUrls = new ArrayList<>();
    @CreatedDate private Instant createdAt;
    @LastModifiedDate private Instant updatedAt;

    @Data public static class ChecklistItem { private String text; private boolean done; }
}
