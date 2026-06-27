package com.flourish.postpilot.ai_service.dto;

/** Structured output produced by the CriticClient; score drives the revision loop. */
public record Critique(int score, String feedback) {
}
