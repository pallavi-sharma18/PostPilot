package com.flourish.postpilot.ai_service.dto;

/** Subset of posts-service's PostDto needed for embedding (extra fields are ignored). */
public record PostSummary(Long id, String content, Long userId) {
}
