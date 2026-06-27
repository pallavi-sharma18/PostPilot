package com.flourish.postpilot.ai_service.controller;

import com.flourish.postpilot.ai_service.dto.ContentRequest;
import com.flourish.postpilot.ai_service.dto.GenerateResult;
import com.flourish.postpilot.ai_service.dto.PostDto;
import com.flourish.postpilot.ai_service.dto.PublishRequest;
import com.flourish.postpilot.ai_service.service.ContentStudioOrchestrator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/core/content")
@RequiredArgsConstructor
public class ContentController {

    private final ContentStudioOrchestrator orchestrator;

    // POST /api/v1/ai/core/content/generate
    @PostMapping("/generate")
    public ResponseEntity<GenerateResult> generate(@RequestBody ContentRequest request) {
        return ResponseEntity.ok(orchestrator.generate(request.topic()));
    }

    // POST /api/v1/ai/core/content/publish  (human-in-the-loop confirmation)
    @PostMapping("/publish")
    public ResponseEntity<PostDto> publish(@RequestBody PublishRequest request) {
        return ResponseEntity.ok(orchestrator.publish(request.content()));
    }
}
