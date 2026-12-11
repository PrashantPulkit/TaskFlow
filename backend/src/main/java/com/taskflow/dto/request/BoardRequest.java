package com.taskflow.dto.request;

import jakarta.validation.constraints.NotBlank;

public record BoardRequest(@NotBlank String name, String description, @NotBlank String workspaceId,
                           String visibility, String backgroundColor) {}
