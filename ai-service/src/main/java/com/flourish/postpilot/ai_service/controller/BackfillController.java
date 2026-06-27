package com.flourish.postpilot.ai_service.controller;

import com.flourish.postpilot.ai_service.service.RagBackfillService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/core/admin")
@RequiredArgsConstructor
public class BackfillController {

    private final RagBackfillService ragBackfillService;

    // POST /api/v1/ai/core/admin/backfill  — run once to embed all existing posts.
    @PostMapping("/backfill")
    public ResponseEntity<Map<String, Integer>> backfill() {
        int embedded = ragBackfillService.backfill();
        return ResponseEntity.ok(Map.of("embedded", embedded));
    }
}
