package com.taskflow.dto.request;
import com.taskflow.entity.enums.Priority;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.*;
public record TaskRequest(@NotBlank String title, String description, @NotBlank String boardId, @NotBlank String listId,
                          Set<String> assigneeIds, Priority priority, List<String> labels, List<String> tags,
                          Instant startDate, Instant dueDate) {}
