package com.flourish.postpilot.ai_service.dto;

import java.util.List;

/** Response of /generate: the moderated draft plus observability of the agentic run. */
public record GenerateResult(String draft, ContentPlan plan, boolean safe,
                             String moderationReason, List<String> trace) {
}
