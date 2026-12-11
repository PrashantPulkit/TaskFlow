package com.taskflow.dto.response;
import java.util.List;
public record BoardSummaryResponse(int total, int completed, int pending, int overdue, int highPriority,
                                   String narrative, List<String> nextActions, boolean aiGenerated) {}
