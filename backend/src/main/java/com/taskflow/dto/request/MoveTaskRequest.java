package com.taskflow.dto.request;
import jakarta.validation.constraints.NotBlank;
public record MoveTaskRequest(@NotBlank String listId, double position) {}
