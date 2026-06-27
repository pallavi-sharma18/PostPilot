package com.flourish.postpilot.ai_service.dto;

import java.util.List;

/** Structured output produced by the PlannerClient. */
public record ContentPlan(String angle, String hook, List<String> keyPoints, String tone) {
}
