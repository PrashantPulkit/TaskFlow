package com.taskflow.controller;

import com.taskflow.dto.response.BoardSummaryResponse;
import com.taskflow.service.AiSummaryService;
import com.taskflow.util.CurrentUser;
import org.springframework.web.bind.annotation.*;

@RestController
public class AiController {
    private final AiSummaryService svc;
    public AiController(AiSummaryService svc) { this.svc = svc; }
    @PostMapping("/api/boards/{boardId}/ai-summary")
    public BoardSummaryResponse summary(@PathVariable String boardId) { return svc.summarize(CurrentUser.id(), boardId); }
}
