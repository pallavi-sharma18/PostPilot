package com.flourish.postpilot.ai_service.service;

import com.flourish.postpilot.ai_service.agent.*;
import com.flourish.postpilot.ai_service.dto.*;
import com.flourish.postpilot.ai_service.tools.ContentStudioTools;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Agentic Content Studio pipeline:
 *   plan -> (agentic) write with tools -> critic self-correction loop -> format -> moderate
 * Publishing is a separate, human-confirmed action.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ContentStudioOrchestrator {

    private static final int MAX_ITERATIONS = 2;
    private static final int PASS_SCORE = 8;

    private final PlannerClient planner;
    private final WriterClient writer;
    private final CriticClient critic;
    private final FormatterClient formatter;
    private final ModerationClient moderation;
    private final ContentStudioTools tools;

    /** Generate a moderated draft. Does NOT auto-publish. */
    public GenerateResult generate(String topic) {
        List<String> trace = new ArrayList<>();

        ContentPlan plan = planner.plan(topic);
        trace.add("PLAN angle=" + plan.angle());

        // Agentic write: the model autonomously calls searchMyPosts / searchNetworkPosts.
        String draft = writer.write("Write a post for this plan:\n" + plan);
        trace.add("WRITE initial draft produced");

        // Self-correction loop.
        for (int i = 0; i < MAX_ITERATIONS; i++) {
            Critique c = critic.critique(draft);
            trace.add("CRITIQUE i=" + i + " score=" + c.score());
            if (c.score() >= PASS_SCORE) {
                break;
            }
            draft = writer.write("Revise this draft per the feedback.\nDRAFT:\n" + draft
                    + "\n\nFEEDBACK:\n" + c.feedback());
            trace.add("REVISE i=" + i);
        }

        String formatted = formatter.format(draft);
        trace.add("FORMAT done");

        ModerationResult mod = moderation.check(formatted);
        trace.add("MODERATE safe=" + mod.safe());

        return new GenerateResult(formatted, plan, mod.safe(), mod.reason(), trace);
    }

    /** Human-confirmed action: re-moderate, then publish. */
    public PostDto publish(String content) {
        ModerationResult mod = moderation.check(content);
        if (!mod.safe()) {
            throw new IllegalStateException("Content rejected: " + mod.reason());
        }
        return tools.publishPost(content);
    }
}
