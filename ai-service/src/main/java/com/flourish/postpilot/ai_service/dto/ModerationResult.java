package com.flourish.postpilot.ai_service.dto;

/** Structured output produced by the ModerationClient; gates publishing. */
public record ModerationResult(boolean safe, String reason) {
}
