package com.taskflow.dto.request;

import jakarta.validation.constraints.NotBlank;

public record BoardListRequest(@NotBlank String name) {}
