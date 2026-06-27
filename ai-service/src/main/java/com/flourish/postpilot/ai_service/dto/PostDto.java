package com.flourish.postpilot.ai_service.dto;

/** Mirror of the posts-service create-post response. */
public record PostDto(Long id, String content, Long userId) {
}
