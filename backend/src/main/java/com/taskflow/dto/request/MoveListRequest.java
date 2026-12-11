package com.taskflow.dto.request;

import jakarta.validation.constraints.Positive;

public record MoveListRequest(@Positive double position) {}
